package com.raddware.flaremap.buildlogic

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The logic of the `.deb` repack that adds the desktop lock's polkit policy (ADR 0013, "Installing it"). */
class PolkitDebTest {
    @Test
    fun thePackageIsExtractedWholeAndRebuiltOwnedByRoot() {
        val deb = File("in", "flaremap_1.0.0_amd64.deb")
        val root = File("work", "root")

        assertEquals(listOf("dpkg-deb", "--raw-extract", deb.path, root.path), dpkgExtractCommand(deb, root))
        assertEquals(
            listOf("dpkg-deb", "--root-owner-group", "--build", root.path, File("out", deb.name).path),
            dpkgBuildCommand(root, File("out", deb.name)),
        )
    }

    @Test
    fun thePolicyIsInstalledWherePolkitReadsActions() {
        assertEquals("usr/share/polkit-1/actions", PolkitDeb.ACTIONS_DIRECTORY)
        assertEquals("packaging/linux/com.raddware.flaremap.policy", PolkitDeb.POLICY_FILE)
    }

    @Test
    fun thePolicysChecksumIsAddedOnceAndOthersAreKept() {
        val before = "aaa  opt/flaremap/bin/Flaremap\nbbb  usr/share/polkit-1/actions/x.policy\n"

        val after = withChecksum(before, "ccc", "usr/share/polkit-1/actions/x.policy")

        assertEquals("aaa  opt/flaremap/bin/Flaremap\nccc  usr/share/polkit-1/actions/x.policy\n", after)
        assertEquals("ddd  a/b\n", withChecksum("", "ddd", "a/b"))
    }

    @Test
    fun theChecksumIsMd5InLowercaseHex() {
        assertEquals("900150983cd24fb0d6963f7d28e17f72", md5Hex("abc".toByteArray()))
    }
}
