package com.example.engine

import android.content.Context
import com.example.model.CustomKeyframe
import com.example.model.JointId
import com.example.model.PoseEasing
import com.example.model.SavedPosePack
import com.example.model.Vec2
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists named custom animation pose packs locally on-device using SharedPreferences JSON.
 */
class PoseLibraryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("kuklalab_pose_packs", Context.MODE_PRIVATE)
    private val keyPacks = "packs_json_v1"

    fun loadAllPacks(): List<SavedPosePack> {
        val raw = prefs.getString(keyPacks, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<SavedPosePack>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val name = obj.getString("name")
                val framesArr = obj.getJSONArray("frames")
                val frames = mutableListOf<CustomKeyframe>()
                for (fIdx in 0 until framesArr.length()) {
                    val fObj = framesArr.getJSONObject(fIdx)
                    val offsetsObj = fObj.getJSONObject("offsets")
                    val offsets = mutableMapOf<JointId, Vec2>()
                    for (joint in JointId.entries) {
                        val jArr = offsetsObj.optJSONArray(joint.name)
                        if (jArr != null && jArr.length() == 2) {
                            offsets[joint] = Vec2(jArr.getDouble(0).toFloat(), jArr.getDouble(1).toFloat())
                        }
                    }
                    val easingName = fObj.optString("easing", PoseEasing.SMOOTH.name)
                    val easing = PoseEasing.entries.firstOrNull { it.name == easingName } ?: PoseEasing.SMOOTH
                    frames += CustomKeyframe(
                        id = fObj.optLong("id", System.nanoTime() + fIdx),
                        label = fObj.optString("label", "Poz ${fIdx + 1}"),
                        normalizedOffsets = offsets,
                        durationSec = fObj.optDouble("durationSec", 0.75).toFloat().coerceIn(0.2f, 3.0f),
                        easing = easing
                    )
                }
                if (frames.isNotEmpty()) {
                    result += SavedPosePack(id = id, name = name, keyframes = frames)
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePack(name: String, keyframes: List<CustomKeyframe>): List<SavedPosePack> {
        val cleanName = name.trim().ifEmpty { "Özel Paket" }
        val existing = loadAllPacks().toMutableList()
        val pack = SavedPosePack(
            id = "pack_${System.currentTimeMillis()}",
            name = cleanName,
            keyframes = keyframes
        )
        existing.add(0, pack)
        val trimmed = existing.take(20)
        persist(trimmed)
        return trimmed
    }

    fun deletePack(packId: String): List<SavedPosePack> {
        val remaining = loadAllPacks().filterNot { it.id == packId }
        persist(remaining)
        return remaining
    }

    private fun persist(packs: List<SavedPosePack>) {
        val root = JSONArray()
        for (pack in packs) {
            val pObj = JSONObject().apply {
                put("id", pack.id)
                put("name", pack.name)
                val framesArr = JSONArray()
                for (kf in pack.keyframes) {
                    val fObj = JSONObject().apply {
                        put("id", kf.id)
                        put("label", kf.label)
                        put("durationSec", kf.durationSec.toDouble())
                        put("easing", kf.easing.name)
                        val offsetsObj = JSONObject()
                        kf.normalizedOffsets.forEach { (joint, vec) ->
                            offsetsObj.put(joint.name, JSONArray().apply {
                                put(vec.x.toDouble())
                                put(vec.y.toDouble())
                            })
                        }
                        put("offsets", offsetsObj)
                    }
                    framesArr.put(fObj)
                }
                put("frames", framesArr)
            }
            root.put(pObj)
        }
        prefs.edit().putString(keyPacks, root.toString()).apply()
    }
}
