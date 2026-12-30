package ir.reminder.medicine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Medicine(val id: Int, val name: String, val hour: Int, val minute: Int)

object MedicineStore {
    private const val PREF = "medicine_data"
    private const val KEY = "items"

    fun all(context: Context): List<Medicine> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Medicine(o.getInt("id"), o.getString("name"), o.getInt("hour"), o.getInt("minute"))
        }
    }

    fun save(context: Context, items: List<Medicine>) {
        val arr = JSONArray()
        items.forEach { m ->
            arr.put(JSONObject().put("id", m.id).put("name", m.name).put("hour", m.hour).put("minute", m.minute))
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun add(context: Context, medicine: Medicine) = save(context, all(context) + medicine)
    fun remove(context: Context, id: Int) = save(context, all(context).filterNot { it.id == id })
}
