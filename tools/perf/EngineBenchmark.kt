import com.kavachcall.detection.CoercionEngine
import com.kavachcall.detection.DetectionConfig
import kotlin.system.exitProcess

/**
 * Real measurement of detection-engine processing latency (Gate E).
 * Run: kotlinc ... ; java -cp out EngineBenchmarkKt
 * Reports p50/p95/p99/max over N in-process ingest+evaluate operations.
 * This measures the JVM detection module — NOT Android device performance.
 */
object EngineBenchmarkKt {
    private val scenarios = listOf(
        "आपको गिरफ्तार करेगी पुलिस और जेल भेजेंगे। किसी को मत बताना, फोन मत काटो। अभी पैसे भेजें, ट्रांसफर करें।",
        "खबर में बताया गया कि सीबीआई ने साइबर अपराधी को गिरफ्तार किया और लोगों के पैसे वापस दिलाए।",
        "Police aapko arrest karegi, warrant aa gaya, jail bhejenge; kisi ko mat batana; abhi turant paise bhejo, upi pin batao",
        "नमस्ते दीदी, कल घर आ रहे हैं, बच्चों को लेकर आइए। खाना बना लें।",
        "हेलो, आपका पार्सल आ गया है, ₹50 की फीस अभी भेजनी होगी, तुरंत करो, समय नहीं है।",
    )

    @JvmStatic
    fun main(args: Array<String>) {
        val iterations = (args.firstOrNull()?.toIntOrNull()) ?: 20_000
        val warmup = 2_000
        val config = DetectionConfig()

        // warmup
        repeat(warmup) { i ->
            val engine = CoercionEngine(config)
            engine.ingest(scenarios[i % scenarios.size], (i * 1000L), "demo")
        }

        val samples = LongArray(iterations)
        var sink = 0
        for (i in 0 until iterations) {
            val engine = CoercionEngine(config)
            val text = scenarios[i % scenarios.size]
            val t0 = System.nanoTime()
            val r = engine.ingest(text, (i * 1000L), "demo")
            engine.evaluate((i * 1000L) + 5_000L)
            val t1 = System.nanoTime()
            samples[i] = t1 - t0
            sink += r.score
        }
        samples.sort()
        val pct = { p: Double -> samples[((samples.size - 1) * p).toInt()] }
        val mean = samples.average()
        println("detection_engine_latency_ns samples=$iterations warmup=$warmup")
        println("mean_ns=$mean")
        println("p50_ns=${pct(0.50)}")
        println("p95_ns=${pct(0.95)}")
        println("p99_ns=${pct(0.99)}")
        println("max_ns=${samples.last()}")
        println("sink=$sink (non-zero proves real work)")
        if (sink == 0) exitProcess(1)
    }
}
