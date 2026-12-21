package com.cutflow.app

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/** Сохранение проекта в JSON (автосохранение). Медиа хранятся как ссылки на файлы, не копируются. */
object ProjectIO {
    fun toJson(p: Project): String {
        val o = JSONObject()
        o.put("v", 1)
        o.put("aspect", p.aspect.toDouble())
        o.put("clips", JSONArray().also { a ->
            p.clips.forEach { c ->
                a.put(JSONObject().apply {
                    put("id", c.id); put("uri", c.uri.toString()); put("img", c.isImage)
                    put("src", c.sourceUs); put("in", c.inUs); put("out", c.outUs)
                    put("speed", c.speed.toDouble()); put("vol", c.volume.toDouble())
                    put("filter", c.filter); put("bri", c.brightness.toDouble()); put("con", c.contrast.toDouble())
                    put("sat", c.saturation.toDouble()); put("zoom", c.zoom.toDouble()); put("rot", c.rotation.toDouble())
                    put("mirror", c.mirror); put("fill", c.fill); put("kb", c.kenBurns)
                    put("tr", c.transition); put("trUs", c.transitionUs)
                })
            }
        })
        o.put("texts", JSONArray().also { a ->
            p.texts.forEach { t ->
                a.put(JSONObject().apply {
                    put("id", t.id); put("text", t.text); put("font", t.font); put("size", t.sizeFrac.toDouble())
                    put("color", t.color); put("stroke", t.strokeColor); put("hasStroke", t.stroke)
                    put("bold", t.bold); put("shadow", t.shadow); put("bg", t.bgColor)
                    put("start", t.startUs); put("dur", t.durUs); put("x", t.x.toDouble()); put("y", t.y.toDouble())
                    put("anim", t.anim)
                })
            }
        })
        o.put("audios", JSONArray().also { a ->
            p.audios.forEach { x ->
                a.put(JSONObject().apply {
                    put("id", x.id); put("name", x.name); put("uri", x.uri?.toString() ?: JSONObject.NULL)
                    put("sfx", x.sfx ?: JSONObject.NULL); put("start", x.startUs); put("srcIn", x.srcInUs)
                    put("dur", x.durUs); put("vol", x.volume.toDouble()); put("music", x.music)
                })
            }
        })
        return o.toString()
    }

    fun fromJson(s: String): Project {
        val o = JSONObject(s)
        val clips = ArrayList<Clip>()
        o.optJSONArray("clips")?.let { a ->
            for (i in 0 until a.length()) {
                val j = a.getJSONObject(i)
                clips += Clip(
                    id = j.getLong("id"), uri = Uri.parse(j.getString("uri")), isImage = j.optBoolean("img"),
                    sourceUs = j.getLong("src"), inUs = j.optLong("in"), outUs = j.optLong("out", j.getLong("src")),
                    speed = j.optDouble("speed", 1.0).toFloat(), volume = j.optDouble("vol", 1.0).toFloat(),
                    filter = j.optString("filter", "none"), brightness = j.optDouble("bri", 0.0).toFloat(),
                    contrast = j.optDouble("con", 1.0).toFloat(), saturation = j.optDouble("sat", 1.0).toFloat(),
                    zoom = j.optDouble("zoom", 1.0).toFloat(), rotation = j.optDouble("rot", 0.0).toFloat(),
                    mirror = j.optBoolean("mirror"), fill = j.optBoolean("fill"), kenBurns = j.optBoolean("kb"),
                    transition = j.optString("tr", "none"), transitionUs = j.optLong("trUs", 700_000L),
                )
            }
        }
        val texts = ArrayList<TextItem>()
        o.optJSONArray("texts")?.let { a ->
            for (i in 0 until a.length()) {
                val j = a.getJSONObject(i)
                texts += TextItem(
                    id = j.getLong("id"), text = j.optString("text"), font = j.optString("font", "sans-serif"),
                    sizeFrac = j.optDouble("size", 0.08).toFloat(), color = j.optInt("color", -1),
                    strokeColor = j.optInt("stroke", 0xFF000000.toInt()), stroke = j.optBoolean("hasStroke", true),
                    bold = j.optBoolean("bold"), shadow = j.optBoolean("shadow", true), bgColor = j.optInt("bg", 0),
                    startUs = j.optLong("start"), durUs = j.optLong("dur", 3_000_000L),
                    x = j.optDouble("x", 0.5).toFloat(), y = j.optDouble("y", 0.5).toFloat(), anim = j.optString("anim", "fade"),
                )
            }
        }
        val audios = ArrayList<AudioItem>()
        o.optJSONArray("audios")?.let { a ->
            for (i in 0 until a.length()) {
                val j = a.getJSONObject(i)
                audios += AudioItem(
                    id = j.getLong("id"), name = j.optString("name"),
                    uri = if (j.isNull("uri")) null else Uri.parse(j.getString("uri")),
                    sfx = if (j.isNull("sfx")) null else j.getString("sfx"),
                    startUs = j.optLong("start"), srcInUs = j.optLong("srcIn"), durUs = j.optLong("dur"),
                    volume = j.optDouble("vol", 1.0).toFloat(), music = j.optBoolean("music"),
                )
            }
        }
        return Project(clips, texts, audios, o.optDouble("aspect", 16.0 / 9.0).toFloat())
    }

    fun maxId(p: Project): Long =
        maxOf(p.clips.maxOfOrNull { it.id } ?: 0L, p.texts.maxOfOrNull { it.id } ?: 0L, p.audios.maxOfOrNull { it.id } ?: 0L)
}
