package com.haushaltsapp.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

class HouseholdPlanner(
    private val state: AppState,
    private val today: LocalDate
) {
    private val people = state.people()
    private val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun tasks(): List<TaskView> = dishwasherTasks() + listOf(bathTask()) + laundryTasks() + bedTasks()

    fun complete(task: TaskView, completedByPersonId: Int = task.personId): AppState {
        require(task.canComplete) { "Aufgabe kann nicht erledigt werden" }
        return when (task.kind) {
            TaskKind.BED -> state.copy(
                bedCompletions = addPersonCompletion(state.bedCompletions, task.personId, task.occurrence)
            )
            TaskKind.LAUNDRY -> state.copy(
                laundryCompletions = addPersonCompletion(state.laundryCompletions, task.personId, task.occurrence)
            )
            TaskKind.BATH -> {
                val occurrence = requireNotNull(task.occurrence) { "Termin fehlt" }
                state.copy(bathCompletions = state.bathCompletions + (occurrence to task.personId))
            }
            TaskKind.DISHWASTER -> {
                require(
                    completedByPersonId == task.personId || completedByPersonId == task.coveragePersonId
                ) { "Diese Person kann den Spülgang nicht erledigen" }
                state.copy(
                    dishwasherCurrentPersonId = (completedByPersonId + 1) % people.size,
                    dishwasherLastCompletedPersonId = completedByPersonId
                )
            }
        }
    }

    private fun bedTasks(): List<TaskView> {
        val occurrence = currentOccurrence(BED_ANCHOR, 14)
        return people.map { person ->
            recurringTask(
                kind = TaskKind.BED,
                title = "Bett beziehen",
                person = person,
                occurrence = occurrence,
                intervalDays = 14,
                completed = state.bedCompletions[person.id]?.contains(occurrence) == true
            )
        }
    }

    private fun bathTask(): TaskView {
        val occurrence = currentOccurrence(ROTATION_ANCHOR, 7)
        val weekIndex = ChronoUnit.DAYS.between(ROTATION_ANCHOR, occurrence) / 7
        val rotationPersonId = Math.floorMod(state.bathRotationStart + weekIndex.toInt(), people.size)
        val completedPersonId = state.bathCompletions[occurrence]
        val displayPerson = people[completedPersonId ?: rotationPersonId]
        return recurringTask(
            kind = TaskKind.BATH,
            title = "Baddienst",
            person = displayPerson,
            occurrence = occurrence,
            intervalDays = 7,
            completed = completedPersonId != null
        )
    }

    private fun laundryTasks(): List<TaskView> {
        val occurrence = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        return people.filter { it.id == 2 || it.id == 3 }.map { person ->
            recurringTask(
                kind = TaskKind.LAUNDRY,
                title = "Wäsche runterbringen",
                person = person,
                occurrence = occurrence,
                intervalDays = 7,
                completed = state.laundryCompletions[person.id]?.contains(occurrence) == true
            )
        }
    }

    private fun dishwasherTasks(): List<TaskView> {
        val currentPersonId = state.dishwasherCurrentPersonId
        val currentPerson = people[currentPersonId]
        val nextPersonId = (currentPersonId + 1) % people.size
        val nextPerson = people[nextPersonId]
        val lastCompletedName = state.dishwasherLastCompletedPersonId?.let { id -> people.getOrNull(id)?.name }
        val currentTask = TaskView(
            kind = TaskKind.DISHWASTER,
            title = "Geschirrspüler",
            personId = currentPerson.id,
            personName = currentPerson.name,
            colorHex = currentPerson.colorHex,
            completed = false,
            statusText = "Jetzt fällig",
            dateText = "Die nächste Person kann übernehmen",
            occurrence = null,
            canComplete = true,
            highlight = true,
            lastCompletedPersonName = lastCompletedName,
            coveragePersonId = nextPerson.id,
            coveragePersonName = nextPerson.name
        )
        val upcomingTasks = (1 until people.size).map { offset ->
            val person = people[(currentPersonId + offset) % people.size]
            TaskView(
                kind = TaskKind.DISHWASTER,
                title = "Geschirrspüler",
                personId = person.id,
                personName = person.name,
                colorHex = person.colorHex,
                completed = false,
                statusText = "Später in der Rotation",
                dateText = "Offene Aufgabe bleibt sichtbar",
                occurrence = null,
                canComplete = false,
                highlight = false
            )
        }
        return listOf(currentTask) + upcomingTasks
    }

    private fun recurringTask(
        kind: TaskKind,
        title: String,
        person: Person,
        occurrence: LocalDate,
        intervalDays: Long,
        completed: Boolean
    ): TaskView {
        val nextDate = if (completed) occurrence.plusDays(intervalDays) else occurrence
        val status = when {
            completed -> "Erledigt"
            occurrence.isAfter(today) -> "Anstehend"
            occurrence.isEqual(today) -> "Heute fällig"
            else -> "Überfällig seit ${format(occurrence)}"
        }
        return TaskView(
            kind = kind,
            title = title,
            personId = person.id,
            personName = person.name,
            colorHex = person.colorHex,
            completed = completed,
            statusText = status,
            dateText = if (completed) "Nächster Termin: ${format(nextDate)}" else "Termin: ${format(occurrence)}",
            occurrence = occurrence,
            canComplete = !completed && !occurrence.isAfter(today),
            highlight = !completed && !occurrence.isAfter(today.plusDays(7))
        )
    }

    private fun currentOccurrence(anchor: LocalDate, intervalDays: Long): LocalDate {
        if (today.isBefore(anchor)) return anchor
        val elapsedDays = ChronoUnit.DAYS.between(anchor, today)
        return anchor.plusDays((elapsedDays / intervalDays) * intervalDays)
    }

    private fun addPersonCompletion(
        completions: Map<Int, Set<LocalDate>>,
        personId: Int,
        occurrence: LocalDate?
    ): Map<Int, Set<LocalDate>> {
        val date = requireNotNull(occurrence) { "Termin fehlt" }
        return completions + (personId to (completions[personId].orEmpty() + date))
    }

    private fun format(date: LocalDate): String = date.format(formatter)

    private companion object {
        val BED_ANCHOR: LocalDate = LocalDate.of(2027, 1, 3)
        val ROTATION_ANCHOR: LocalDate = LocalDate.of(2027, 1, 3)
    }
}
