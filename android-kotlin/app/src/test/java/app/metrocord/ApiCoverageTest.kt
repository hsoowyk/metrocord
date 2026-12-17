package app.metrocord

import app.metrocord.net.Api
import app.metrocord.net.Rest
import app.metrocord.test.Env
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.reflect.KParameter
import kotlin.reflect.full.callSuspendBy
import kotlin.reflect.full.declaredMemberFunctions
import kotlin.reflect.jvm.jvmErasure

/**
 * Chama TODAS as funções de [Api], uma por vez, contra o servidor falso e confere que cada
 * requisição (método + rota) existe na documentação do discord.food (endpoints.tsv).
 * Gera app/build/reports/api-coverage.md.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ApiCoverageTest {
    data class Doc(val group: String, val method: String, val segments: List<String>, val name: String)

    private val docs: List<Doc> = javaClass.classLoader!!.getResourceAsStream("endpoints.tsv")!!.bufferedReader().readLines()
        .mapNotNull { l -> l.split('\t').takeIf { it.size >= 4 }?.let { Doc(it[0], it[1], it[2].substringBefore('?').trim('/').split('/'), it[3]) } }

    private fun match(method: String, path: String): Doc? {
        val seg = path.substringBefore('?').trim('/').split('/')
        return docs.firstOrNull { d ->
            d.method == method && d.segments.size == seg.size && d.segments.zip(seg).all { (a, b) -> (a.startsWith("{") && a.endsWith("}")) || a == b || java.net.URLDecoder.decode(b, "UTF-8") == a }
        }
    }

    private fun arg(p: KParameter): Any? {
        val c = p.type.jvmErasure
        return when (c) {
            Long::class -> 111111111111111111L
            Int::class -> 1
            Double::class -> 1.0
            Float::class -> 1f
            Boolean::class -> false
            String::class -> if (p.name?.contains("emoji", true) == true) "👍" else "teste"
            JSONObject::class -> JSONObject().put("name", "teste")
            JSONArray::class -> JSONArray()
            List::class, Collection::class, Iterable::class -> emptyList<Any>()
            Set::class -> emptySet<Any>()
            Map::class -> emptyMap<String, Any>()
            else -> if (p.type.isMarkedNullable) null else error("tipo sem valor de teste: ${p.type}")
        }
    }

    @Test fun everyApiFunctionHitsADocumentedEndpoint() {
        Rest.API = Env.fake.api
        Rest.init(androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir)
        Rest.token = "fake-token"
        val rows = mutableListOf<String>()
        val problems = mutableListOf<String>()
        val functions = Api::class.declaredMemberFunctions.filter { it.isSuspend && it.visibility == kotlin.reflect.KVisibility.PUBLIC }.sortedBy { it.name }
        for (f in functions) {
            val mark = Env.fake.requests.size
            val args = mutableMapOf<KParameter, Any?>()
            f.parameters.forEach { p ->
                when {
                    p.kind == KParameter.Kind.INSTANCE -> args[p] = Api
                    p.isOptional -> {}
                    else -> args[p] = arg(p)
                }
            }
            val error = runCatching { runBlocking { withTimeout(10_000) { f.callSuspendBy(args) } } }.exceptionOrNull()
            val reqs = Env.fake.requests.drop(mark)
            if (reqs.isEmpty()) {
                problems += "${f.name}: nenhuma requisição (${error?.let { it.cause ?: it }})"
                rows += "| `${f.name}` | — | — | ❌ sem requisição |"
                continue
            }
            for (r in reqs.distinctBy { it.method + it.path }) {
                val doc = match(r.method, r.path)
                if (doc == null) problems += "${f.name}: ${r.method} ${r.path} não está documentado"
                assertTrue("Authorization enviado em ${f.name}", r.headers["authorization"] == "fake-token" || r.path.startsWith("/auth/"))
                rows += "| `${f.name}` | ${r.method} | `${r.path}` | ${doc?.let { "✅ ${it.name} (${it.group})" } ?: "❌ não documentado"} |"
            }
        }
        val report = buildString {
            appendLine("# Cobertura da API (gerado pelo ApiCoverageTest)\n")
            appendLine("Funções testadas: ${functions.size} · Endpoints documentados: ${docs.size} · Problemas: ${problems.size}\n")
            appendLine("| Função | Método | Rota chamada | Documentação |"); appendLine("|---|---|---|---|")
            rows.forEach(::appendLine)
            val used = rows.mapNotNull { Regex("✅ (.+) \\(").find(it)?.groupValues?.get(1) }.toSet()
            appendLine("\n## Endpoints documentados ainda não usados (${docs.count { it.name !in used }})\n")
            docs.filter { it.name !in used }.groupBy { it.group }.forEach { (g, l) -> appendLine("- **$g**: " + l.joinToString(", ") { it.name }) }
        }
        File("build/reports").mkdirs(); File("build/reports/api-coverage.md").writeText(report)
        assertTrue("Problemas na API:\n" + problems.joinToString("\n"), problems.isEmpty())
    }
}
