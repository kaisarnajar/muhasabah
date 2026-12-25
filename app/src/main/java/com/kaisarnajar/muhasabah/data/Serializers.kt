package com.kaisarnajar.muhasabah.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/** The API's formats: money as decimal strings, dates as YYYY-MM-DD, moments as ISO 8601 UTC. */
typealias Money = @Serializable(MoneySerializer::class) BigDecimal
typealias Day = @Serializable(DaySerializer::class) LocalDate
typealias Moment = @Serializable(MomentSerializer::class) Instant

abstract class TextSerializer<T>(name: String, private val parse: (String) -> T, private val print: (T) -> String) :
    KSerializer<T> {
    override val descriptor = PrimitiveSerialDescriptor(name, PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): T = parse(decoder.decodeString())
    override fun serialize(encoder: Encoder, value: T) = encoder.encodeString(print(value))
}

object MoneySerializer : TextSerializer<BigDecimal>("Money", ::BigDecimal, BigDecimal::toPlainString)
object DaySerializer : TextSerializer<LocalDate>("Day", LocalDate::parse, LocalDate::toString)
object MomentSerializer : TextSerializer<Instant>("Moment", Instant::parse, Instant::toString)

val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}
