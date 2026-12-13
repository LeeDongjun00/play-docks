package me.magnum.melonds.playdock

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RomHeaderTest {
    @Test
    fun gameBoyIdentificationUsesHeaderAndChecksum() {
        val gb = ByteArray(0x150)
        byteArrayOf(0xce.toByte(), 0xed.toByte(), 0x66, 0x66, 0xcc.toByte(), 0x0d).copyInto(gb, 0x104)
        gb[0x14d] = (-25).toByte()
        assertEquals(SystemType.GB, RomHeader.identify(gb, "wrong.gba"))
        gb[0x143] = 0x80.toByte()
        gb[0x14d] = (-25 - 128).toByte()
        assertEquals(SystemType.GBC, RomHeader.identify(gb, "wrong.gb"))
        gb[0x14d] = 0
        assertNull(RomHeader.identify(gb, "broken.gbc"))
    }

    @Test
    fun gameBoyAdvanceIdentificationRequiresFixedByteAndChecksum() {
        val gba = ByteArray(0xc0)
        byteArrayOf(0x24, 0xff.toByte(), 0xae.toByte(), 0x51, 0x69, 0x9a.toByte()).copyInto(gba, 4)
        gba[0xb2] = 0x96.toByte()
        gba[0xbd] = (-0x19 - 0x96).toByte()
        assertEquals(SystemType.GBA, RomHeader.identify(gba, "fixture.bin"))
        gba[0xb2] = 0
        assertNull(RomHeader.identify(gba, "fixture.gba"))
    }

    @Test
    fun dsHomebrewWithGbaLogoStillRequiresDsHeaderCrc() {
        val ds = dsHeader("####")
        assertEquals(SystemType.DS, RomHeader.identify(ds, "homebrew.nds"))
        ds[0x26] = 1
        assertNull(RomHeader.identify(ds, "homebrew.nds"))
    }

    @Test
    fun dsRetailUsesTheSameLogoWithoutTheHomebrewCode() {
        assertEquals(SystemType.DS, RomHeader.identify(dsHeader("ABCK"), "retail.nds"))
        assertEquals(SystemType.DS, RomHeader.identify(dsHeader("ABCK"), "retail.dsi"))
    }

    private fun dsHeader(gameCode: String): ByteArray {
        val ds = ByteArray(0x160)
        gameCode.toByteArray().copyInto(ds, 0xc)
        byteArrayOf(0x24, 0xff.toByte(), 0xae.toByte(), 0x51, 0x69, 0x9a.toByte()).copyInto(ds, 0xc0)
        var crc = 0xffff
        ds.take(0x15e).forEach { value ->
            crc = crc xor (value.toInt() and 255)
            repeat(8) { crc = (crc ushr 1) xor (if (crc and 1 == 1) 0xa001 else 0) }
        }
        ds[0x15e] = crc.toByte()
        ds[0x15f] = (crc ushr 8).toByte()
        return ds
    }

    @Test
    fun ambiguousIsoRequiresPlatformChoice() {
        val iso = ByteArray(RomHeader.HEADER_BYTES)
        "CD001".toByteArray().copyInto(iso, 0x8001)
        assertNull(RomHeader.identify(iso, "ambiguous.iso"))
        assertTrue(RomHeader.pspChoice(iso, "ambiguous.iso"))
        "PSP GAME".toByteArray().copyInto(iso, 0x8008)
        assertEquals(SystemType.PSP, RomHeader.identify(iso, "validated.iso"))
    }

    @Test
    fun libraryScanOnlyReadsTheHeaderNeededForEachFile() {
        val ds = dsHeader("ABCK").copyOf(RomHeader.HEADER_BYTES)
        val header = RomHeader.readForName(ds.inputStream(), "fixture.nds")
        assertEquals(0x160, header.size)
        assertEquals(SystemType.DS, RomHeader.identify(header, "fixture.nds"))
        val iso = ByteArray(RomHeader.HEADER_BYTES)
        "CD001".toByteArray().copyInto(iso, 0x8001)
        "PSP GAME".toByteArray().copyInto(iso, 0x8008)
        assertEquals(SystemType.PSP, RomHeader.identify(RomHeader.readForName(iso.inputStream(), "game.ISO"), "game.ISO"))
    }

    @Test
    fun smallInvalidFilesAreRejected() {
        SystemType.entries.forEach { assertNull(RomHeader.identify(byteArrayOf(1, 2), "test." + it.name)) }
    }

    @Test
    fun boundedCopyAcceptsExactLimit() {
        val data = ByteArray(41_000) { it.toByte() }
        val output = ByteArrayOutputStream()
        GameFiles.transfer(ByteArrayInputStream(data), output, data.size)
        assertArrayEquals(data, output.toByteArray())
    }

    @Test(expected = IOException::class)
    fun boundedCopyRejectsLargerFiles() {
        GameFiles.transfer(ByteArrayInputStream(ByteArray(41_000)), ByteArrayOutputStream(), 40_000)
    }
}
