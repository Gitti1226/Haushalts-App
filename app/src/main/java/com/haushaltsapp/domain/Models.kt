package com.haushaltsapp.domain

import java.time.LocalDate

data class Person(
    val id: Int,
    val name: String,
    val colorHex: String
)

enum class TaskKind {
    BED,
    LAUNDRY,
    BATH,
    DISHWASTER
}

data class TaskView(
    val kind: TaskKind,
    val title: String,
    val personId: Int,
    val personName: String,
    val colorHex: String,
    val completed: Boolean,
    val statusText: String,
    val dateText: String,
    val occurrence: LocalDate?,
    val canComplete: Boolean,
    val highlight: Boolean,
    val lastCompletedPersonName: String? = null,
    val coveragePersonId: Int? = null,
    val coveragePersonName: String? = null
) {
    val feedbackText: String
        get() = when (kind) {
            TaskKind.DISHWASTER, TaskKind.BATH -> "Danke das du dich an den Haushaltsaufgaben beteiligst 😊"
            TaskKind.LAUNDRY, TaskKind.BED -> "super gemacht 👍"
        }
}

data class AppState(
    val names: List<String>,
    val bathRotationStart: Int,
    val dishwasherRotationStart: Int,
    val bedCompletions: Map<Int, Set<LocalDate>>,
    val laundryCompletions: Map<Int, Set<LocalDate>>,
    val bathCompletions: Map<LocalDate, Int>,
    val dishwasherCurrentPersonId: Int,
    val dishwasherLastCompletedPersonId: Int?
) {
    fun people(): List<Person> = defaultPeople.map { person ->
        person.copy(name = names.getOrElse(person.id) { person.name })
    }

    companion object {
        val defaultPeople = listOf(
            Person(0, "Jeremy", "#F2C94C"),
            Person(1, "Zoey", "#F48FB1"),
            Person(2, "Lucy", "#81D4FA"),
            Person(3, "Levy", "#1E3A8A")
        )

        fun initial(): AppState = AppState(
            names = defaultPeople.map { it.name },
            bathRotationStart = 0,
            dishwasherRotationStart = 0,
            bedCompletions = emptyMap(),
            laundryCompletions = emptyMap(),
            bathCompletions = emptyMap(),
            dishwasherCurrentPersonId = 0,
            dishwasherLastCompletedPersonId = null
        )
    }
}
