package com.haushaltsapp.data

import com.haushaltsapp.domain.AppState
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object BackupCodec {
    private const val VERSION = 1

    fun toJson(state: AppState): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("names", stringArray(state.names))
        root.put("bathRotationStart", state.bathRotationStart)
        root.put("dishwasherRotationStart", state.dishwasherRotationStart)
        root.put("bedCompletions", personDateCompletions(state.bedCompletions))
        root.put("laundryCompletions", personDateCompletions(state.laundryCompletions))
        val bathCompletions = JSONObject()
        state.bathCompletions.forEach { (date, personId) ->
            bathCompletions.put(date.toString(), personId)
        }
        root.put("bathCompletions", bathCompletions)
        root.put("dishwasherCurrentPersonId", state.dishwasherCurrentPersonId)
        if (state.dishwasherLastCompletedPersonId == null) {
            root.put("dishwasherLastCompletedPersonId", JSONObject.NULL)
        } else {
            root.put("dishwasherLastCompletedPersonId", state.dishwasherLastCompletedPersonId)
        }
        return root.toString()
    }

    fun fromJson(text: String): AppState {
        val root = JSONObject(text)
        require(root.getInt("version") == VERSION) { "Nicht unterstützte Sicherungsversion" }
        val namesArray = root.getJSONArray("names")
        require(namesArray.length() == 4) { "Namen unvollständig" }
        val names = (0 until namesArray.length()).map { namesArray.getString(it).trim() }
        require(names.all { it.isNotEmpty() }) { "Namen dürfen nicht leer sein" }
        val bathRotationStart = validPersonId(root.getInt("bathRotationStart"))
        val dishwasherRotationStart = validPersonId(root.getInt("dishwasherRotationStart"))
        val bedCompletions = parsePersonDateCompletions(root.getJSONObject("bedCompletions"))
        val laundryCompletions = parsePersonDateCompletions(root.getJSONObject("laundryCompletions"))
        val bathObject = root.getJSONObject("bathCompletions")
        val bathCompletions = mutableMapOf<LocalDate, Int>()
        val bathKeys = bathObject.keys()
        while (bathKeys.hasNext()) {
            val key = bathKeys.next()
            bathCompletions[LocalDate.parse(key)] = validPersonId(bathObject.getInt(key))
        }
        val dishwasherCurrentPersonId = validPersonId(root.getInt("dishwasherCurrentPersonId"))
        val dishwasherLastCompletedPersonId = if (
            !root.has("dishwasherLastCompletedPersonId") || root.isNull("dishwasherLastCompletedPersonId")
        ) {
            null
        } else {
            validPersonId(root.getInt("dishwasherLastCompletedPersonId"))
        }
        return AppState(
            names = names,
            bathRotationStart = bathRotationStart,
            dishwasherRotationStart = dishwasherRotationStart,
            bedCompletions = bedCompletions,
            laundryCompletions = laundryCompletions,
            bathCompletions = bathCompletions,
            dishwasherCurrentPersonId = dishwasherCurrentPersonId,
            dishwasherLastCompletedPersonId = dishwasherLastCompletedPersonId
        )
    }

    private fun stringArray(values: List<String>): JSONArray {
        val array = JSONArray()
        values.forEach { array.put(it) }
        return array
    }

    private fun personDateCompletions(completions: Map<Int, Set<LocalDate>>): JSONObject {
        val result = JSONObject()
        completions.forEach { (personId, dates) ->
            val array = JSONArray()
            dates.sorted().forEach { array.put(it.toString()) }
            result.put(personId.toString(), array)
        }
        return result
    }

    private fun parsePersonDateCompletions(objectValue: JSONObject): Map<Int, Set<LocalDate>> {
        val result = mutableMapOf<Int, Set<LocalDate>>()
        val keys = objectValue.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val personId = validPersonId(key.toInt())
            val dates = objectValue.getJSONArray(key)
            val parsedDates = mutableSetOf<LocalDate>()
            for (index in 0 until dates.length()) {
                parsedDates.add(LocalDate.parse(dates.getString(index)))
            }
            result[personId] = parsedDates
        }
        return result
    }

    private fun validPersonId(value: Int): Int {
        require(value in 0..3) { "Ungültige Person" }
        return value
    }
}
