package app.painmeter.core.route

import app.painmeter.core.climb.ClimbFinder
import app.painmeter.core.climb.RouteProfile
import kotlin.test.Test

class GpxStressTest {
    private fun gpx(n: Int, ext: Boolean, zeroEvery: Int = 0): String {
        val sb = StringBuilder("<?xml version=\"1.0\"?><gpx><trk><name>Test</name><trkseg>\n")
        var lat = 45.0; var lon = 5.7; var ele = 300.0
        for (i in 0 until n) {
            lat += 0.00003; lon += 0.00002; ele += Math.sin(i / 300.0)
            val (la, lo) = if (zeroEvery > 0 && i % zeroEvery == 0) 0.0 to 0.0 else lat to lon
            sb.append("<trkpt lat=\"$la\" lon=\"$lo\"><ele>$ele</ele><time>2026-01-01T00:00:00Z</time>")
            if (ext) sb.append("<extensions><gpxtpx:TrackPointExtension><gpxtpx:hr>150</gpxtpx:hr><gpxtpx:cad>85</gpxtpx:cad></gpxtpx:TrackPointExtension></extensions>")
            sb.append("</trkpt>\n")
        }
        return sb.append("</trkseg></trk></gpx>").toString()
    }

    private fun run(label: String, xml: String) {
        val t0 = System.nanoTime()
        val r = GpxParser.parse(xml)
        val t1 = System.nanoTime()
        val p = RouteProfile(r)
        val c = ClimbFinder.find(p)
        val t2 = System.nanoTime()
        println("$label: ${xml.length / 1000} kB, ${r.points.size} pts, ${(r.lengthM / 1000).toInt()} km, parse ${(t1 - t0) / 1_000_000} ms, profile+climbs ${(t2 - t1) / 1_000_000} ms, ${c.size} climbs")
    }

    @Test fun stress() {
        run("small", gpx(2_000, false))
        run("strava 40k", gpx(40_000, true))
        run("zeros", gpx(5_000, false, zeroEvery = 1000))
    }
}

class PiolencGpxTest {
    @Test fun stravaRunRoute() {
        val xml = javaClass.getResource("/piolenc.gpx")!!.readText()
        val r = GpxParser.parse(xml, "x")
        val p = RouteProfile(r)
        val c = ClimbFinder.find(p)
        val turns = TurnDetector.find(r)
        val f = RouteFollower(r)
        var t = 0L
        for (d in generateSequence(0.0) { it + 3.0 }.takeWhile { it <= r.lengthM }) {
            val q = r.pointAt(d); t += 1000; f.update(t, q.lat, q.lon)
        }
        println("piolenc: ${r.name} ${r.points.size} pts ${r.lengthM.toInt()} m gain ${r.gainM} climbs ${c.size} turns ${turns.size}")
    }
}
