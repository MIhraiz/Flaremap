package com.raddware.flaremap

import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_BYTE
import java.lang.foreign.ValueLayout.JAVA_INT
import java.lang.foreign.ValueLayout.JAVA_LONG
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.WrongMethodTypeException
import java.util.concurrent.atomic.AtomicReference

private const val MAC_OBJC_LIBRARY = "/usr/lib/libobjc.A.dylib"
private const val MAC_SYSTEM_LIBRARY = "/usr/lib/libSystem.B.dylib"
private const val FOUNDATION_LIBRARY = "/System/Library/Frameworks/Foundation.framework/Foundation"
private const val LOCAL_AUTHENTICATION_LIBRARY =
    "/System/Library/Frameworks/LocalAuthentication.framework/LocalAuthentication"

/** `kLAPolicyDeviceOwnerAuthentication` (`LAPublicDefines.h`): biometry or the Watch, then the account password. */
private const val POLICY_DEVICE_OWNER_AUTHENTICATION = 2L

/**
 * Block ABI (clang's "Block Implementation Specification"): `struct Block_literal_1 { void *isa; int flags; int
 * reserved; void (*invoke)(...); struct Block_descriptor_1 *descriptor; }`, 32 bytes on LP64, and the descriptor `{
 * unsigned long reserved; unsigned long size; const char *signature; }` with the signature present under
 * `BLOCK_HAS_SIGNATURE`.
 */
private const val BLOCK_IS_GLOBAL = 1 shl 28
private const val BLOCK_HAS_SIGNATURE = 1 shl 30
private const val BLOCK_SIZE = 32L
private const val BLOCK_FLAGS_OFFSET = 8L
private const val BLOCK_INVOKE_OFFSET = 16L
private const val BLOCK_DESCRIPTOR_OFFSET = 24L
private const val DESCRIPTOR_SIZE = 24L
private const val DESCRIPTOR_SIZE_OFFSET = 8L
private const val DESCRIPTOR_SIGNATURE_OFFSET = 16L

/**
 * The reply block's Objective-C type encoding, `void (^)(BOOL, NSError *)`: `v` the result, `@?` the block, then
 * `BOOL`, which is `bool` (`B`) on Apple silicon and `signed char` (`c`) on Intel, then `@` the error.
 */
private fun replySignature(arch: String): String = if (arch == "aarch64") "v@?B@" else "v@?c@"

/**
 * The target of the reply block's upcall stub (ADR 0013, "The reply block is a foreign-function trampoline"). The
 * block captures nothing, so its one reply goes to the single pending request ([expect]), which the lock's
 * one-prompt-at-a-time order guarantees; a reply with no request pending is dropped. [reply] is found by name through a
 * method-handle lookup, so the desktop ProGuard configuration keeps it by name (`desktopApp/proguard-rules.pro`).
 *
 * An exception that leaves an upcall ends the virtual machine (`Linker`'s Javadoc), so the pending handler catches the
 * types its calls document; [reply] itself does nothing that throws.
 */
internal object MacReplyUpcall {
    /** `void invoke(struct Block_literal_1 *, BOOL success, NSError *error)`. */
    val descriptor: FunctionDescriptor = FunctionDescriptor.ofVoid(ADDRESS, JAVA_BYTE, ADDRESS)

    private val pending = AtomicReference<((Boolean, MemorySegment) -> Unit)?>(null)

    /** Makes [handler] the receiver of the next reply, on the framework's thread, with the raw error pointer. */
    fun expect(handler: (Boolean, MemorySegment) -> Unit) {
        pending.set(handler)
    }

    /** Drops the pending request, for an evaluation that did not start. */
    fun forget() {
        pending.set(null)
    }

    /** An upcall stub of [reply] in [arena]. */
    fun stub(arena: Arena): MemorySegment {
        val target = MethodHandles.lookup().findStatic(MacReplyUpcall::class.java, "reply", descriptor.toMethodType())
        return Linker.nativeLinker().upcallStub(target, descriptor, arena)
    }

    /**
     * The upcall's target: hands the reply to the pending request, if any. Kept by name for ProGuard. Its first
     * argument is the block itself, which captures nothing, so it is ignored.
     */
    @JvmStatic
    fun reply(ignored: MemorySegment, success: Byte, error: MemorySegment) {
        pending.getAndSet(null)?.invoke(success.toInt() != 0, error)
    }
}

/**
 * The real LocalAuthentication calls (ADR 0013, "macOS"), through the Objective-C runtime as `MacMotionReader` does:
 * `objc_msgSend` called with the exact types of each message. The reply block is one global block in
 * `Arena.global()` whose `invoke` is the upcall stub of [MacReplyUpcall]. Objects that methods return autoreleased
 * are drained by an autorelease pool around each call, since the lock thread has none. Libraries are loaded on the
 * first call, not before.
 */
internal class MacLockNatives : MacLockSeam {
    private val runtime: MacRuntime by lazy { MacRuntime() }

    override fun canEvaluate(): MacCheck = runtime.withPool { objc ->
        Arena.ofConfined().use { arena ->
            val context = objc.newContext()
            try {
                val error = arena.allocate(ADDRESS)
                // - (BOOL)canEvaluatePolicy:(LAPolicy)policy error:(NSError * __autoreleasing *)error
                val can = objc.sendPolicyError.invokeWithArguments(
                    context,
                    objc.selector("canEvaluatePolicy:error:"),
                    POLICY_DEVICE_OWNER_AUTHENTICATION,
                    error,
                ) as Byte
                if (can.toInt() != 0) MacCheck.Can else MacCheck.Cannot(objc.codeOf(error.get(ADDRESS, 0)))
            } finally {
                objc.release(context)
            }
        }
    }

    override fun evaluate(reason: String, reply: (MacReply) -> Unit): MacEvaluation = runtime.withPool { objc ->
        val context = objc.newContext()
        MacReplyUpcall.expect { success, error -> reply(MacReply(success, objc.codeOrNull(error))) }
        try {
            val text = objc.string(reason)
            try {
                // - (void)evaluatePolicy:(LAPolicy)policy localizedReason:(NSString *)localizedReason
                //       reply:(void(^)(BOOL success, NSError * __nullable error))reply
                objc.sendEvaluate.invokeWithArguments(
                    context,
                    objc.selector("evaluatePolicy:localizedReason:reply:"),
                    POLICY_DEVICE_OWNER_AUTHENTICATION,
                    text,
                    objc.replyBlock,
                )
            } finally {
                objc.release(text)
            }
        } catch (failure: IllegalArgumentException) {
            abandon(objc, context, failure)
        } catch (failure: IllegalStateException) {
            abandon(objc, context, failure)
        } catch (failure: WrongMethodTypeException) {
            abandon(objc, context, failure)
        } catch (failure: ClassCastException) {
            abandon(objc, context, failure)
        }
        ContextEvaluation(objc, context)
    }

    /** An evaluation that did not start: no reply will come, so the request and the context are dropped. */
    private fun abandon(objc: MacRuntime, context: MemorySegment, failure: RuntimeException): Nothing {
        MacReplyUpcall.forget()
        objc.release(context)
        throw failure
    }

    private class ContextEvaluation(private val objc: MacRuntime, private val context: MemorySegment) :
        MacEvaluation {
        override fun invalidate() {
            objc.withPool { it.sendVoid.invokeWithArguments(context, it.selector("invalidate")) }
        }

        override fun release() {
            objc.release(context)
        }
    }
}

/** The Objective-C runtime calls, LocalAuthentication loaded first so `LAContext` exists. */
private class MacRuntime {
    private val linker = Linker.nativeLinker()
    private val objc: SymbolLookup

    init {
        SymbolLookup.libraryLookup(FOUNDATION_LIBRARY, Arena.global())
        SymbolLookup.libraryLookup(LOCAL_AUTHENTICATION_LIBRARY, Arena.global())
        objc = SymbolLookup.libraryLookup(MAC_OBJC_LIBRARY, Arena.global())
    }

    private val send = symbol(objc, "objc_msgSend")
    private val getClass = link("objc_getClass", FunctionDescriptor.of(ADDRESS, ADDRESS))
    private val registerName = link("sel_registerName", FunctionDescriptor.of(ADDRESS, ADDRESS))
    private val poolPush = link("objc_autoreleasePoolPush", FunctionDescriptor.of(ADDRESS))
    private val poolPop = link("objc_autoreleasePoolPop", FunctionDescriptor.ofVoid(ADDRESS))
    val sendForObject: MethodHandle = linker.downcallHandle(send, FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS))
    val sendVoid: MethodHandle = linker.downcallHandle(send, FunctionDescriptor.ofVoid(ADDRESS, ADDRESS))
    val sendForLong: MethodHandle = linker.downcallHandle(send, FunctionDescriptor.of(JAVA_LONG, ADDRESS, ADDRESS))
    val sendWithText: MethodHandle =
        linker.downcallHandle(send, FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS, ADDRESS))
    val sendPolicyError: MethodHandle =
        linker.downcallHandle(send, FunctionDescriptor.of(JAVA_BYTE, ADDRESS, ADDRESS, JAVA_LONG, ADDRESS))
    val sendEvaluate: MethodHandle =
        linker.downcallHandle(send, FunctionDescriptor.ofVoid(ADDRESS, ADDRESS, JAVA_LONG, ADDRESS, ADDRESS))

    /** The global reply block, built once; it lives as long as the app, as a global block does. */
    val replyBlock: MemorySegment = globalBlock(Arena.global())

    private fun globalBlock(arena: Arena): MemorySegment {
        val system = SymbolLookup.libraryLookup(MAC_SYSTEM_LIBRARY, arena)
        // `_NSConcreteGlobalBlock`, exported by libsystem_blocks through libSystem; the isa is its address.
        val isa = symbol(system, "_NSConcreteGlobalBlock")
        val descriptor = arena.allocate(DESCRIPTOR_SIZE, ADDRESS.byteAlignment())
        descriptor.set(JAVA_LONG, DESCRIPTOR_SIZE_OFFSET, BLOCK_SIZE)
        descriptor.set(
            ADDRESS,
            DESCRIPTOR_SIGNATURE_OFFSET,
            arena.allocateFrom(replySignature(System.getProperty("os.arch").orEmpty())),
        )
        val block = arena.allocate(BLOCK_SIZE, ADDRESS.byteAlignment())
        block.set(ADDRESS, 0, isa)
        block.set(JAVA_INT, BLOCK_FLAGS_OFFSET, BLOCK_IS_GLOBAL or BLOCK_HAS_SIGNATURE)
        block.set(ADDRESS, BLOCK_INVOKE_OFFSET, MacReplyUpcall.stub(arena))
        block.set(ADDRESS, BLOCK_DESCRIPTOR_OFFSET, descriptor)
        return block
    }

    fun <T> withPool(call: (MacRuntime) -> T): T {
        val pool = poolPush.invokeWithArguments() as MemorySegment
        try {
            return call(this)
        } finally {
            poolPop.invokeWithArguments(pool)
        }
    }

    fun selector(name: String): MemorySegment = Arena.ofConfined().use { arena ->
        registerName.invokeWithArguments(arena.allocateFrom(name)) as MemorySegment
    }

    /** `[[LAContext alloc] init]`, owned by the caller. */
    fun newContext(): MemorySegment {
        val contextClass = Arena.ofConfined().use { arena ->
            getClass.invokeWithArguments(arena.allocateFrom("LAContext")) as MemorySegment
        }
        require(contextClass.address() != 0L) { "No LAContext class" }
        val allocated = sendForObject.invokeWithArguments(contextClass, selector("alloc")) as MemorySegment
        val context = sendForObject.invokeWithArguments(allocated, selector("init")) as MemorySegment
        require(context.address() != 0L) { "LAContext init answered nil" }
        return context
    }

    /** `[[NSString alloc] initWithUTF8String:]`, owned by the caller. */
    fun string(text: String): MemorySegment {
        val stringClass = Arena.ofConfined().use { arena ->
            getClass.invokeWithArguments(arena.allocateFrom("NSString")) as MemorySegment
        }
        val allocated = sendForObject.invokeWithArguments(stringClass, selector("alloc")) as MemorySegment
        return Arena.ofConfined().use { arena ->
            sendWithText.invokeWithArguments(allocated, selector("initWithUTF8String:"), arena.allocateFrom(text))
                as MemorySegment
        }
    }

    fun release(objectPointer: MemorySegment) {
        if (objectPointer.address() != 0L) sendVoid.invokeWithArguments(objectPointer, selector("release"))
    }

    /** `[error code]`, or null for no error. */
    fun codeOf(error: MemorySegment): Long? =
        if (error.address() == 0L) null else sendForLong.invokeWithArguments(error, selector("code")) as Long

    /**
     * [codeOf] inside the upcall, where nothing may be thrown: a failure of the call is read as an error with no
     * code, which maps to "not available". The types are those `invokeWithArguments` and the arena document.
     */
    fun codeOrNull(error: MemorySegment): Long? = try {
        codeOf(error)
    } catch (_: IllegalArgumentException) {
        UNKNOWN_CODE
    } catch (_: IllegalStateException) {
        UNKNOWN_CODE
    } catch (_: WrongMethodTypeException) {
        UNKNOWN_CODE
    } catch (_: ClassCastException) {
        UNKNOWN_CODE
    } catch (_: WrongThreadException) {
        UNKNOWN_CODE
    }

    private fun link(name: String, descriptor: FunctionDescriptor): MethodHandle =
        linker.downcallHandle(symbol(objc, name), descriptor)

    private companion object {
        /** No `LAError` has this code, so it maps to "not available". */
        const val UNKNOWN_CODE = Long.MIN_VALUE

        fun symbol(library: SymbolLookup, name: String): MemorySegment =
            requireNotNull(library.find(name).orElse(null)) { "No native function $name" }
    }
}
