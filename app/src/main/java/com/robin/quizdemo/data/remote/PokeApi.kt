package com.robin.quizdemo.data.remote

import com.robin.quizdemo.BuildConfig
import com.robin.quizdemo.data.model.PokemonDetail
import com.robin.quizdemo.data.model.SpeciesDto
import com.robin.quizdemo.data.model.SpeciesPage
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.util.concurrent.TimeUnit

object PokeApi {

    private const val ENDPOINT = "https://graphql.pokeapi.co/v1beta2"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    private val SPECIES_SEARCH_QUERY = """
        query(${'$'}limit: Int!, ${'$'}offset: Int!, ${'$'}name: String!) {
          pokemonspecies(limit: ${'$'}limit, offset: ${'$'}offset, where: {name: {_ilike: ${'$'}name}}) {
            id
            name
            capture_rate
            pokemoncolor {
              id
              name
            }
            pokemons {
              id
              name
              pokemonabilities {
                id
                ability {
                  name
                }
              }
            }
          }
          pokemonspecies_aggregate(where: {name: {_ilike: ${'$'}name}}) {
            aggregate { count }
          }
        }
    """

    private val POKEMON_DETAIL_QUERY = """
        query(${'$'}id: Int!) {
          pokemon(where: {id: {_eq: ${'$'}id}}) {
            id
            name
            height
            weight
            base_experience
            pokemonspecy { pokemoncolor { name } }
            pokemontypes { type { name } }
            pokemonabilities { ability { name } }
            pokemonstats { base_stat stat { name } }
          }
        }
    """

    private suspend fun execute(query: String, variables: JsonObject): JsonObject =
        suspendCancellableCoroutine { continuation ->
            val requestBody = buildJsonObject {
                put("query", JsonPrimitive(query))
                put("variables", variables)
            }.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder().url(ENDPOINT).post(requestBody).build()
            val call = client.newCall(request)
            // 协程被取消（如新搜索顶掉旧搜索）时同步中止底层 HTTP 请求
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onResponse(call: Call, response: Response) {
                    response.use { resp ->
                        try {
                            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                            val text = resp.body?.string() ?: throw IOException("空响应")
                            if (continuation.isActive) continuation.resume(parseData(text))
                        } catch (e: Exception) {
                            if (continuation.isActive) continuation.resumeWithException(e)
                        }
                    }
                }

                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resumeWithException(e)
                }
            })
        }

    private fun parseData(text: String): JsonObject {
        val root = json.parseToJsonElement(text).jsonObject
        val errors = root["errors"] as? JsonArray
        if (errors != null) {
            val message = errors.firstOrNull()
                ?.jsonObject?.get("message")?.jsonPrimitive?.content ?: "GraphQL 请求失败"
            throw IOException(message)
        }
        return root["data"]?.jsonObject ?: throw IOException("响应缺少 data")
    }

    suspend fun searchSpecies(namePattern: String, limit: Int, offset: Int): SpeciesPage {
        val variables = buildJsonObject {
            put("limit", JsonPrimitive(limit))
            put("offset", JsonPrimitive(offset))
            put("name", JsonPrimitive(namePattern))
        }
        val data = execute(SPECIES_SEARCH_QUERY, variables)
        val items = data["pokemonspecies"]?.jsonArray
            ?.map { json.decodeFromJsonElement<SpeciesDto>(it.jsonObject) }
            ?: emptyList()
        val total = data["pokemonspecies_aggregate"]
            ?.jsonObject?.get("aggregate")
            ?.jsonObject?.get("count")?.jsonPrimitive?.int
            ?: items.size
        return SpeciesPage(items = items, total = total)
    }

    suspend fun getPokemon(id: Int): PokemonDetail {
        val variables = buildJsonObject { put("id", JsonPrimitive(id)) }
        val data = execute(POKEMON_DETAIL_QUERY, variables)
        val list = data["pokemon"]?.jsonArray ?: throw IOException("宝可梦不存在")
        if (list.isEmpty()) throw IOException("未找到该宝可梦")
        return json.decodeFromJsonElement<PokemonDetail>(list.first().jsonObject)
    }
}
