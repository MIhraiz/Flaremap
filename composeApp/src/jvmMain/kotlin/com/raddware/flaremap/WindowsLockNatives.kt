package com.raddware.flaremap

import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemoryLayout
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_BYTE
import java.lang.foreign.ValueLayout.JAVA_INT
import java.lang.foreign.ValueLayout.JAVA_LONG
import java.lang.foreign.ValueLayout.JAVA_SHORT
import java.lang.invoke.MethodHandle
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.UUID

/** `Windows.Security.Credentials.UI.UserConsentVerifier`, the activatable class of Hello's consent check. */
private const val CONSENT_VERIFIER_CLASS = "Windows.Security.Credentials.UI.UserConsentVerifier"

/**
 * Interface IDs. `IUserConsentVerifierStatics`: `windows.security.credentials.ui.idl` (mingw-w64 and Wine headers).
 * `IUserConsentVerifierInterop`: `userconsentverifierinterop.h`, as in the Windows metadata (windows-rs,
 * `Win32/System/WinRT`). `IAsyncOperation<UserConsentVerificationResult>`, the interface the interop is asked to
 * return: `windows.security.credentials.ui.h` (`IID___FIAsyncOperation_1_UserConsentVerificationResult`), equal to
 * the parameterized IID computed from `IAsyncOperation`'s `9fc2b0bb-e446-44e2-aa61-9cab8f636af2`. `IAsyncInfo`:
 * `asyncinfo.idl`.
 */
private val IID_CONSENT_VERIFIER_STATICS = UUID.fromString("af4f3f91-564c-4ddc-b8b5-973447627c65")
private val IID_CONSENT_VERIFIER_INTEROP = UUID.fromString("39e050c3-4e74-441a-8dc0-b81104df949c")
private val IID_ASYNC_VERIFICATION = UUID.fromString("fd596ffd-2318-558f-9dbe-d21df43764a5")
private val IID_ASYNC_INFO = UUID.fromString("00000036-0000-0000-c000-000000000046")

/**
 * Vtable slots. Every interface here derives from `IInspectable`: `QueryInterface` 0, `AddRef` 1, `Release` 2,
 * `GetIids` 3, `GetRuntimeClassName` 4, `GetTrustLevel` 5; its own methods follow in declaration order.
 */
private const val SLOT_QUERY_INTERFACE = 0
private const val SLOT_RELEASE = 2

/** `IUserConsentVerifierStatics`: `CheckAvailabilityAsync` 6, `RequestVerificationAsync` 7. */
private const val SLOT_CHECK_AVAILABILITY = 6

/** `IUserConsentVerifierInterop`: `RequestVerificationForWindowAsync` 6, its only method. */
private const val SLOT_REQUEST_FOR_WINDOW = 6

/** `IAsyncOperation<T>`: `put_Completed` 6, `get_Completed` 7, `GetResults` 8. */
private const val SLOT_GET_RESULTS = 8

/** `IAsyncInfo`: `get_Id` 6, `get_Status` 7, `get_ErrorCode` 8, `Cancel` 9, `Close` 10. */
private const val SLOT_GET_STATUS = 7
private const val SLOT_CANCEL = 9
private const val SLOT_CLOSE = 10

/** `RO_INIT_MULTITHREADED` (`roapi.h`). */
private const val RO_INIT_MULTITHREADED = 1

/**
 * `HRESULT`s (`winerror.h`). `RoInitialize`'s `RPC_E_CHANGED_MODE` (`0x80010106`) is a failure like any other: the
 * lock thread is never in a single-threaded apartment.
 */
private const val E_NOINTERFACE = 0x80004002.toInt()
private const val E_POINTER = 0x80004003.toInt()
private const val E_FAIL = 0x80004005.toInt()
private const val REGDB_E_CLASSNOTREG = 0x80040154.toInt()

/** `CREDUIWIN_ENUMERATE_CURRENT_USER` (`wincred.h`): the prompt lists the signed-in account. */
private const val CREDUIWIN_ENUMERATE_CURRENT_USER = 0x200

/** `Interactive` of `SECURITY_LOGON_TYPE` (`ntsecapi.h`), the logon type Chromium's check uses. */
private const val LOGON_INTERACTIVE = 2

/** `TokenUser` of `TOKEN_INFORMATION_CLASS` and `TOKEN_QUERY` (`winnt.h`). */
private const val TOKEN_USER_CLASS = 1
private const val TOKEN_QUERY = 0x0008

/** `GetCurrentProcess()`'s pseudo-handle, `(HANDLE)-1`, a constant its Learn page documents. */
private const val CURRENT_PROCESS = -1L

/** The logon's origin and token source name (`TOKEN_SOURCE_LENGTH` is 8 characters: exactly this name). */
private const val LOGON_SOURCE = "Flaremap"
private const val TOKEN_SOURCE_LENGTH = 8L

/** `Data4` of a `GUID`: its eight bytes in the order the text form gives them. */
private val GUID_DATA4: ValueLayout.OfLong = JAVA_LONG.withOrder(ByteOrder.BIG_ENDIAN).withByteAlignment(1)

/** `GUID` (`guiddef.h`): `Data1` 32 bits, `Data2` and `Data3` 16 bits, in native order; then `Data4`. */
private val GUID = MemoryLayout.structLayout(
    JAVA_INT.withName("Data1"),
    JAVA_SHORT.withName("Data2"),
    JAVA_SHORT.withName("Data3"),
    GUID_DATA4.withName("Data4"),
)

/** `CREDUI_INFOW` (`wincred.h`): `DWORD cbSize; HWND hwndParent; PCWSTR pszMessageText, pszCaptionText; HBITMAP`. */
private val CREDUI_INFO = MemoryLayout.structLayout(
    JAVA_INT.withName("cbSize"),
    MemoryLayout.paddingLayout(JAVA_INT.byteSize()),
    ADDRESS.withName("hwndParent"),
    ADDRESS.withName("pszMessageText"),
    ADDRESS.withName("pszCaptionText"),
    ADDRESS.withName("hbmBanner"),
)

/** `LSA_STRING` (`ntsecapi.h`): `USHORT Length; USHORT MaximumLength; PCHAR Buffer`. */
private val LSA_STRING = MemoryLayout.structLayout(
    JAVA_SHORT.withName("Length"),
    JAVA_SHORT.withName("MaximumLength"),
    MemoryLayout.paddingLayout(JAVA_INT.byteSize()),
    ADDRESS.withName("Buffer"),
)

/** `TOKEN_SOURCE` (`winnt.h`): `CHAR SourceName[8]; LUID SourceIdentifier` (`DWORD LowPart; LONG HighPart`). */
private val TOKEN_SOURCE = MemoryLayout.structLayout(
    MemoryLayout.sequenceLayout(TOKEN_SOURCE_LENGTH, JAVA_BYTE).withName("SourceName"),
    JAVA_INT.withName("LowPart"),
    JAVA_INT.withName("HighPart"),
)

/** `LUID` (`winnt.h`): two 32-bit halves. */
private val LUID = MemoryLayout.structLayout(JAVA_INT.withName("LowPart"), JAVA_INT.withName("HighPart"))

/** `QUOTA_LIMITS` (`winnt.h`): five `SIZE_T` and a `LARGE_INTEGER`, 48 bytes on x64. */
private const val QUOTA_LIMITS_FIELDS = 6L
private val QUOTA_LIMITS = MemoryLayout.sequenceLayout(QUOTA_LIMITS_FIELDS, JAVA_LONG)

/**
 * The real Windows calls (ADR 0013, "Windows"), through the foreign function API with no upcall: Windows Runtime
 * interfaces are called through their vtables ([WindowsRuntimeCalls]), and the password prompt and the logon are
 * plain functions ([WindowsCredentialCalls]). Every call runs on the lock thread. Libraries are loaded on the first
 * call, not before. Each function's C signature is quoted from its Microsoft Learn page or the SDK headers.
 */
internal class WindowsLockNatives : WindowsLockSeam {
    private val api: WindowsApi by lazy { WindowsApi(Linker.nativeLinker()) }
    private val runtime: WindowsRuntimeCalls by lazy { WindowsRuntimeCalls(api) }
    private val credentials: WindowsCredentialCalls by lazy { WindowsCredentialCalls(api) }

    override fun startHelloCheck(): WindowsStart = Arena.ofConfined().use { arena ->
        when (val factory = runtime.factory(arena, IID_CONSENT_VERIFIER_STATICS)) {
            is ComFactory.Found -> runtime.checkAvailability(arena, factory.pointer)
            ComFactory.Missing -> WindowsStart.Missing
            is ComFactory.Failed -> WindowsStart.Failed(factory.hresult)
        }
    }

    override fun startHelloVerification(window: Long, message: String): WindowsStart = Arena.ofConfined().use { arena ->
        when (val factory = runtime.factory(arena, IID_CONSENT_VERIFIER_INTEROP)) {
            is ComFactory.Found -> runtime.requestVerification(arena, factory.pointer, window, message)
            ComFactory.Missing -> WindowsStart.Missing
            is ComFactory.Failed -> WindowsStart.Failed(factory.hresult)
        }
    }

    override fun prompt(window: Long, caption: String, message: String, authError: Int): WindowsPrompt =
        credentials.prompt(window, caption, message, authError)

    override fun logOn(credential: WindowsCredential): WindowsLogon = credentials.logOn(credential)

    override fun wipe(credential: WindowsCredential) {
        credentials.wipe(credential)
    }
}

/** What asking for an activation factory gave. */
private sealed interface ComFactory {
    class Found(val pointer: MemorySegment) : ComFactory

    /** `REGDB_E_CLASSNOTREG` or `E_NOINTERFACE`: not on this Windows. */
    data object Missing : ComFactory

    class Failed(val hresult: Int) : ComFactory
}

/**
 * Hello through the Windows Runtime: the lock thread joins the multithreaded apartment on its first call
 * (`RoInitialize`, never undone: the thread lives as long as the app), and each interface pointer is released by the
 * function that got it, or by [WindowsOperation.close].
 */
private class WindowsRuntimeCalls(private val api: WindowsApi) {
    private val linker = Linker.nativeLinker()
    private val inApartment = ThreadLocal.withInitial { false }

    /** The activation factory of the consent verifier as the interface [iid], owned by the caller. */
    fun factory(arena: Arena, iid: UUID): ComFactory {
        val joined = joinApartment()
        val className = if (joined == 0) hString(arena, CONSENT_VERIFIER_CLASS) else null
        if (className == null) return ComFactory.Failed(if (joined == 0) E_FAIL else joined)
        return try {
            val out = arena.allocate(ADDRESS)
            // HRESULT RoGetActivationFactory(HSTRING activatableClassId, REFIID iid, void **factory)
            val hresult = api.activationFactory.invokeWithArguments(className, guid(arena, iid), out) as Int
            when {
                hresult == E_NOINTERFACE || hresult == REGDB_E_CLASSNOTREG -> ComFactory.Missing
                hresult < 0 -> ComFactory.Failed(hresult)
                else -> ComFactory.Found(out.get(ADDRESS, 0))
            }
        } finally {
            // HRESULT WindowsDeleteString(HSTRING string)
            api.deleteString.invokeWithArguments(className)
        }
    }

    /** `CheckAvailabilityAsync` on [statics], which is released after. */
    fun checkAvailability(arena: Arena, statics: MemorySegment): WindowsStart = try {
        val out = arena.allocate(ADDRESS)
        // HRESULT CheckAvailabilityAsync(IAsyncOperation<UserConsentVerifierAvailability> **result)
        val hresult = comCall(statics, SLOT_CHECK_AVAILABILITY, out)
        operationOf(arena, hresult, out.get(ADDRESS, 0))
    } finally {
        release(statics)
    }

    /** `RequestVerificationForWindowAsync` on [interop], which is released after. */
    fun requestVerification(arena: Arena, interop: MemorySegment, window: Long, message: String): WindowsStart = try {
        val text = hString(arena, message)
        if (text == null) {
            WindowsStart.Failed(E_FAIL)
        } else {
            try {
                val out = arena.allocate(ADDRESS)
                // HRESULT RequestVerificationForWindowAsync(HWND appWindow, HSTRING message, REFIID riid,
                //   void **asyncOperation)
                val hresult = comCall(
                    interop,
                    SLOT_REQUEST_FOR_WINDOW,
                    MemorySegment.ofAddress(window),
                    text,
                    guid(arena, IID_ASYNC_VERIFICATION),
                    out,
                )
                operationOf(arena, hresult, out.get(ADDRESS, 0))
            } finally {
                api.deleteString.invokeWithArguments(text)
            }
        }
    } finally {
        release(interop)
    }

    /** `RoInitialize(RO_INIT_MULTITHREADED)` once on this thread: 0 when the thread is in, else the failure. */
    private fun joinApartment(): Int {
        if (inApartment.get()) return 0
        val hresult = api.roInitialize.invokeWithArguments(RO_INIT_MULTITHREADED) as Int
        if (hresult >= 0) inApartment.set(true)
        return if (hresult < 0) hresult else 0
    }

    /**
     * A started operation from [hresult] and the `IAsyncOperation<T>` [pointer] a call returned: its `IAsyncInfo` is
     * asked for, and both are released by [WindowsOperation.close].
     */
    private fun operationOf(arena: Arena, hresult: Int, pointer: MemorySegment): WindowsStart {
        if (hresult < 0 || pointer.address() == 0L) {
            return when {
                hresult == E_NOINTERFACE -> WindowsStart.Missing
                hresult < 0 -> WindowsStart.Failed(hresult)
                else -> WindowsStart.Failed(E_POINTER)
            }
        }
        val out = arena.allocate(ADDRESS)
        // HRESULT QueryInterface(REFIID riid, void **ppvObject)
        val asked = comCall(pointer, SLOT_QUERY_INTERFACE, guid(arena, IID_ASYNC_INFO), out)
        if (asked < 0) release(pointer)
        return if (asked < 0) {
            WindowsStart.Failed(asked)
        } else {
            WindowsStart.Started(ComOperation(pointer, out.get(ADDRESS, 0)))
        }
    }

    /** One Windows Runtime operation, as its `IAsyncOperation<T>` and its `IAsyncInfo`. */
    private inner class ComOperation(private val operation: MemorySegment, private val info: MemorySegment) :
        WindowsOperation {
        override fun status(): Int = Arena.ofConfined().use { arena ->
            val status = arena.allocate(JAVA_INT)
            // HRESULT get_Status(AsyncStatus *status)
            val hresult = comCall(info, SLOT_GET_STATUS, status)
            if (hresult < 0) hresult else status.get(JAVA_INT, 0)
        }

        override fun result(): WindowsAnswer = Arena.ofConfined().use { arena ->
            val result = arena.allocate(JAVA_INT)
            // HRESULT GetResults(TResult *results), the result an enum of 32 bits
            val hresult = comCall(operation, SLOT_GET_RESULTS, result)
            if (hresult < 0) WindowsAnswer.Failed(hresult) else WindowsAnswer.Value(result.get(JAVA_INT, 0))
        }

        override fun cancel() {
            // HRESULT Cancel()
            comCall(info, SLOT_CANCEL)
        }

        override fun close() {
            // HRESULT Close()
            comCall(info, SLOT_CLOSE)
            release(info)
            release(operation)
        }
    }

    /**
     * Calls slot [slot] of the COM interface [pointer] with [arguments], every one a pointer (an `HWND` and an
     * `HSTRING` are handles of pointer size); every method here returns an `HRESULT` (`Release` a `ULONG` count, read
     * the same way and not used).
     */
    private fun comCall(pointer: MemorySegment, slot: Int, vararg arguments: MemorySegment): Int {
        val vtable = pointer.reinterpret(ADDRESS.byteSize()).get(ADDRESS, 0)
            .reinterpret(ADDRESS.byteSize() * (slot + 1))
        val function = vtable.getAtIndex(ADDRESS, slot.toLong())
        val descriptor = arguments.fold(FunctionDescriptor.of(JAVA_INT, ADDRESS)) { described, _ ->
            described.appendArgumentLayouts(ADDRESS)
        }
        return linker.downcallHandle(function, descriptor).invokeWithArguments(listOf(pointer) + arguments) as Int
    }

    private fun release(pointer: MemorySegment) {
        // ULONG Release()
        comCall(pointer, SLOT_RELEASE)
    }

    /** An `HSTRING` of [text], deleted by the caller; null when it cannot be made. */
    private fun hString(arena: Arena, text: String): MemorySegment? {
        val out = arena.allocate(ADDRESS)
        // HRESULT WindowsCreateString(PCNZWCH sourceString, UINT32 length, HSTRING *string)
        val hresult = api.createString.invokeWithArguments(wide(arena, text), text.length, out) as Int
        return if (hresult < 0) null else out.get(ADDRESS, 0)
    }
}

/**
 * The password prompt and the check of what it returns, as Chromium does it (ADR 0013): `LsaLogonUser` of the sealed
 * buffer over `LsaConnectUntrusted`, then the logged-on token's user compared with this process's.
 */
private class WindowsCredentialCalls(private val api: WindowsApi) {
    fun prompt(window: Long, caption: String, message: String, authError: Int): WindowsPrompt =
        Arena.ofConfined().use { arena ->
            val info = arena.allocate(CREDUI_INFO)
            info.set(JAVA_INT, offsetOf(CREDUI_INFO, "cbSize"), CREDUI_INFO.byteSize().toInt())
            info.set(ADDRESS, offsetOf(CREDUI_INFO, "hwndParent"), MemorySegment.ofAddress(window))
            info.set(ADDRESS, offsetOf(CREDUI_INFO, "pszMessageText"), wide(arena, message))
            info.set(ADDRESS, offsetOf(CREDUI_INFO, "pszCaptionText"), wide(arena, caption))
            val authPackage = arena.allocate(JAVA_INT)
            val outBuffer = arena.allocate(ADDRESS)
            val outSize = arena.allocate(JAVA_INT)
            val save = arena.allocate(JAVA_INT)
            // DWORD CredUIPromptForWindowsCredentialsW(PCREDUI_INFOW pUiInfo, DWORD dwAuthError,
            //   ULONG *pulAuthPackage, LPCVOID pvInAuthBuffer, ULONG ulInAuthBufferSize, LPVOID *ppvOutAuthBuffer,
            //   ULONG *pulOutAuthBufferSize, BOOL *pfSave, DWORD dwFlags)
            val code = api.prompt.invokeWithArguments(
                info,
                authError,
                authPackage,
                MemorySegment.NULL,
                0,
                outBuffer,
                outSize,
                save,
                CREDUIWIN_ENUMERATE_CURRENT_USER,
            ) as Int
            if (code == WindowsError.SUCCESS) {
                WindowsPrompt.Entered(
                    WindowsCredential(
                        address = outBuffer.get(ADDRESS, 0).address(),
                        size = outSize.get(JAVA_INT, 0),
                        authenticationPackage = authPackage.get(JAVA_INT, 0),
                    ),
                )
            } else {
                WindowsPrompt.Ended(code)
            }
        }

    fun logOn(credential: WindowsCredential): WindowsLogon = Arena.ofConfined().use { arena ->
        val handle = arena.allocate(ADDRESS)
        // NTSTATUS LsaConnectUntrusted(PHANDLE LsaHandle)
        val connected = api.connectUntrusted.invokeWithArguments(handle) as Int
        if (connected == 0) {
            val lsa = handle.get(ADDRESS, 0)
            try {
                logOnThrough(arena, lsa, credential)
            } finally {
                // NTSTATUS LsaDeregisterLogonProcess(HANDLE LsaHandle)
                api.deregister.invokeWithArguments(lsa)
            }
        } else {
            WindowsLogon(winError(connected), sameAccount = false)
        }
    }

    fun wipe(credential: WindowsCredential) {
        if (credential.address == 0L) return
        val buffer = MemorySegment.ofAddress(credential.address)
        // SecureZeroMemory is an inline function of `winnt.h` (RtlSecureZeroMemory), not an export, so the buffer is
        // zeroed through the segment, a write to native memory that the JIT does not remove.
        buffer.reinterpret(credential.size.toLong()).fill(0)
        // void CoTaskMemFree(LPVOID pv)
        api.taskMemFree.invokeWithArguments(buffer)
    }

    private fun logOnThrough(arena: Arena, lsa: MemorySegment, credential: WindowsCredential): WindowsLogon {
        val profile = arena.allocate(ADDRESS)
        val token = arena.allocate(ADDRESS)
        // NTSTATUS LsaLogonUser(HANDLE LsaHandle, PLSA_STRING OriginName, SECURITY_LOGON_TYPE LogonType,
        //   ULONG AuthenticationPackage, PVOID AuthenticationInformation, ULONG AuthenticationInformationLength,
        //   PTOKEN_GROUPS LocalGroups, PTOKEN_SOURCE SourceContext, PVOID *ProfileBuffer,
        //   PULONG ProfileBufferLength, PLUID LogonId, PHANDLE Token, PQUOTA_LIMITS Quotas, PNTSTATUS SubStatus)
        val status = api.logonUser.invokeWithArguments(
            lsa,
            origin(arena),
            LOGON_INTERACTIVE,
            credential.authenticationPackage,
            MemorySegment.ofAddress(credential.address),
            credential.size,
            MemorySegment.NULL,
            tokenSource(arena),
            profile,
            arena.allocate(JAVA_INT),
            arena.allocate(LUID),
            token,
            arena.allocate(QUOTA_LIMITS),
            arena.allocate(JAVA_INT),
        ) as Int
        if (status != 0) return WindowsLogon(winError(status), sameAccount = false)
        val logonToken = token.get(ADDRESS, 0)
        return try {
            WindowsLogon(WindowsError.SUCCESS, sameAccount = sameAccount(arena, logonToken))
        } finally {
            val profileBuffer = profile.get(ADDRESS, 0)
            // NTSTATUS LsaFreeReturnBuffer(PVOID Buffer)
            if (profileBuffer.address() != 0L) api.freeReturnBuffer.invokeWithArguments(profileBuffer)
            // BOOL CloseHandle(HANDLE hObject)
            api.closeHandle.invokeWithArguments(logonToken)
        }
    }

    /** The logon's `OriginName`, [LOGON_SOURCE] in ASCII. */
    private fun origin(arena: Arena): MemorySegment {
        val origin = arena.allocate(LSA_STRING)
        origin.set(JAVA_SHORT, offsetOf(LSA_STRING, "Length"), LOGON_SOURCE.length.toShort())
        origin.set(JAVA_SHORT, offsetOf(LSA_STRING, "MaximumLength"), (LOGON_SOURCE.length + 1).toShort())
        origin.set(
            ADDRESS,
            offsetOf(LSA_STRING, "Buffer"),
            arena.allocateFrom(LOGON_SOURCE, StandardCharsets.US_ASCII),
        )
        return origin
    }

    /** The logon's `SourceContext`: [LOGON_SOURCE], and a new locally unique id. */
    private fun tokenSource(arena: Arena): MemorySegment {
        val source = arena.allocate(TOKEN_SOURCE)
        val name = LOGON_SOURCE.toByteArray(StandardCharsets.US_ASCII)
        MemorySegment.copy(name, 0, source, JAVA_BYTE, offsetOf(TOKEN_SOURCE, "SourceName"), name.size)
        // BOOL AllocateLocallyUniqueId(PLUID Luid), into SourceIdentifier
        api.allocateLuid.invokeWithArguments(source.asSlice(offsetOf(TOKEN_SOURCE, "LowPart")))
        return source
    }

    /** Whether [logonToken]'s user is this process's user (`EqualSid`); false when either cannot be read. */
    private fun sameAccount(arena: Arena, logonToken: MemorySegment): Boolean {
        val processTokenOut = arena.allocate(ADDRESS)
        // BOOL OpenProcessToken(HANDLE ProcessHandle, DWORD DesiredAccess, PHANDLE TokenHandle)
        val opened = api.openProcessToken.invokeWithArguments(
            MemorySegment.ofAddress(CURRENT_PROCESS),
            TOKEN_QUERY,
            processTokenOut,
        ) as Int
        if (opened == 0) return false
        val processToken = processTokenOut.get(ADDRESS, 0)
        return try {
            val processSid = userSid(arena, processToken)
            val logonSid = userSid(arena, logonToken)
            // BOOL EqualSid(PSID pSid1, PSID pSid2)
            processSid != null && logonSid != null && api.equalSid.invokeWithArguments(processSid, logonSid) as Int != 0
        } finally {
            api.closeHandle.invokeWithArguments(processToken)
        }
    }

    /**
     * The user SID of [token] from `TokenUser` (`TOKEN_USER` starts with `SID_AND_ATTRIBUTES`, whose first field is the
     * `PSID`), kept in [arena]; null when it cannot be read. The first call asks for the size, as Chromium does.
     */
    private fun userSid(arena: Arena, token: MemorySegment): MemorySegment? {
        val needed = arena.allocate(JAVA_INT)
        // BOOL GetTokenInformation(HANDLE TokenHandle, TOKEN_INFORMATION_CLASS TokenInformationClass,
        //   LPVOID TokenInformation, DWORD TokenInformationLength, PDWORD ReturnLength)
        api.tokenInformation.invokeWithArguments(token, TOKEN_USER_CLASS, MemorySegment.NULL, 0, needed)
        val size = needed.get(JAVA_INT, 0)
        if (size <= 0) return null
        val user = arena.allocate(size.toLong(), ADDRESS.byteAlignment())
        val read = api.tokenInformation.invokeWithArguments(token, TOKEN_USER_CLASS, user, size, needed) as Int
        return if (read == 0) null else user.get(ADDRESS, 0).takeUnless { it.address() == 0L }
    }

    /** `ULONG LsaNtStatusToWinError(NTSTATUS Status)`. */
    private fun winError(status: Int): Int = api.ntStatusToWinError.invokeWithArguments(status) as Int
}

/** The Windows functions, linked once on the first call. */
private class WindowsApi(private val linker: Linker) {
    private val combase = library("combase")
    private val credui = library("credui")
    private val secur32 = library("secur32")
    private val advapi32 = library("advapi32")
    private val kernel32 = library("kernel32")
    private val ole32 = library("ole32")

    val roInitialize: MethodHandle = link(combase, "RoInitialize", JAVA_INT, JAVA_INT)
    val activationFactory: MethodHandle = link(combase, "RoGetActivationFactory", JAVA_INT, ADDRESS, ADDRESS, ADDRESS)
    val createString: MethodHandle = link(combase, "WindowsCreateString", JAVA_INT, ADDRESS, JAVA_INT, ADDRESS)
    val deleteString: MethodHandle = link(combase, "WindowsDeleteString", JAVA_INT, ADDRESS)
    val prompt: MethodHandle = link(
        credui,
        "CredUIPromptForWindowsCredentialsW",
        JAVA_INT,
        ADDRESS,
        JAVA_INT,
        ADDRESS,
        ADDRESS,
        JAVA_INT,
        ADDRESS,
        ADDRESS,
        ADDRESS,
        JAVA_INT,
    )
    val connectUntrusted: MethodHandle = link(secur32, "LsaConnectUntrusted", JAVA_INT, ADDRESS)
    val logonUser: MethodHandle = link(
        secur32,
        "LsaLogonUser",
        JAVA_INT,
        ADDRESS,
        ADDRESS,
        JAVA_INT,
        JAVA_INT,
        ADDRESS,
        JAVA_INT,
        ADDRESS,
        ADDRESS,
        ADDRESS,
        ADDRESS,
        ADDRESS,
        ADDRESS,
        ADDRESS,
        ADDRESS,
    )
    val freeReturnBuffer: MethodHandle = link(secur32, "LsaFreeReturnBuffer", JAVA_INT, ADDRESS)
    val deregister: MethodHandle = link(secur32, "LsaDeregisterLogonProcess", JAVA_INT, ADDRESS)
    val ntStatusToWinError: MethodHandle = link(advapi32, "LsaNtStatusToWinError", JAVA_INT, JAVA_INT)
    val allocateLuid: MethodHandle = link(advapi32, "AllocateLocallyUniqueId", JAVA_INT, ADDRESS)
    val openProcessToken: MethodHandle = link(advapi32, "OpenProcessToken", JAVA_INT, ADDRESS, JAVA_INT, ADDRESS)
    val tokenInformation: MethodHandle =
        link(advapi32, "GetTokenInformation", JAVA_INT, ADDRESS, JAVA_INT, ADDRESS, JAVA_INT, ADDRESS)
    val equalSid: MethodHandle = link(advapi32, "EqualSid", JAVA_INT, ADDRESS, ADDRESS)
    val closeHandle: MethodHandle = link(kernel32, "CloseHandle", JAVA_INT, ADDRESS)
    val taskMemFree: MethodHandle = linker.downcallHandle(
        symbol(ole32, "CoTaskMemFree"),
        FunctionDescriptor.ofVoid(ADDRESS),
    )

    private fun library(name: String): SymbolLookup = SymbolLookup.libraryLookup(name, Arena.global())

    private fun link(
        library: SymbolLookup,
        name: String,
        result: ValueLayout,
        vararg arguments: ValueLayout,
    ): MethodHandle = linker.downcallHandle(symbol(library, name), FunctionDescriptor.of(result, *arguments))

    private fun symbol(library: SymbolLookup, name: String): MemorySegment =
        requireNotNull(library.find(name).orElse(null)) { "No native function $name" }
}

/** A `GUID` of [uuid], in [arena]. */
private fun guid(arena: Arena, uuid: UUID): MemorySegment {
    val segment = arena.allocate(GUID)
    val high = uuid.mostSignificantBits
    segment.set(JAVA_INT, offsetOf(GUID, "Data1"), (high ushr Int.SIZE_BITS).toInt())
    segment.set(JAVA_SHORT, offsetOf(GUID, "Data2"), (high ushr Short.SIZE_BITS).toShort())
    segment.set(JAVA_SHORT, offsetOf(GUID, "Data3"), high.toShort())
    segment.set(GUID_DATA4, offsetOf(GUID, "Data4"), uuid.leastSignificantBits)
    return segment
}

/** The byte offset of the field [name] in [layout]. */
private fun offsetOf(layout: MemoryLayout, name: String): Long =
    layout.byteOffset(MemoryLayout.PathElement.groupElement(name))

/** A null-terminated UTF-16 string of [text]. */
private fun wide(arena: Arena, text: String): MemorySegment = arena.allocateFrom(text, StandardCharsets.UTF_16LE)
