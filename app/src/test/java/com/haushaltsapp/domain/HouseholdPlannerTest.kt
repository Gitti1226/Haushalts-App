package com.haushaltsapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HouseholdPlannerTest {
    private val anchor: LocalDate = LocalDate.of(2027, 1, 3)

    @Test
    fun bedBeforeStartIsUpcomingAndNotCompletable() {
        val planner = HouseholdPlanner(AppState.initial(), LocalDate.of(2026, 12, 20))
        val beds = planner.tasks().filter { it.kind == TaskKind.BED }
        assertEquals(4, beds.size)
        assertTrue(beds.all { it.occurrence == anchor })
        assertTrue(beds.all { !it.canComplete })
        assertTrue(beds.all { it.statusText == "Anstehend" })
    }

    @Test
    fun bedCompletionIsIndependentAndNextDateIsCalculated() {
        val planner = HouseholdPlanner(AppState.initial(), anchor)
        val jeremy = personTask(planner, TaskKind.BED, 0)
        assertTrue(jeremy.canComplete)
        val updated = planner.complete(jeremy)
        val afterCompletion = HouseholdPlanner(updated, anchor)
        assertTrue(personTask(afterCompletion, TaskKind.BED, 0).completed)
        assertEquals("Nächster Termin: 17.01.2027", personTask(afterCompletion, TaskKind.BED, 0).dateText)
        assertFalse(personTask(afterCompletion, TaskKind.BED, 1).completed)
    }

    @Test
    fun bedStartsNewOccurrenceAfterFourteenDays() {
        val state = AppState.initial().copy(
            bedCompletions = mapOf(0 to setOf(anchor))
        )
        val planner = HouseholdPlanner(state, anchor.plusDays(14))
        val jeremy = personTask(planner, TaskKind.BED, 0)
        assertFalse(jeremy.completed)
        assertEquals(anchor.plusDays(14), jeremy.occurrence)
        assertTrue(jeremy.canComplete)
    }

    @Test
    fun laundryCompletionIsIndependent() {
        val planner = HouseholdPlanner(AppState.initial(), anchor)
        val updated = planner.complete(personTask(planner, TaskKind.LAUNDRY, 2))
        val afterCompletion = HouseholdPlanner(updated, anchor)
        assertTrue(personTask(afterCompletion, TaskKind.LAUNDRY, 2).completed)
        assertFalse(personTask(afterCompletion, TaskKind.LAUNDRY, 3).completed)
    }

    @Test
    fun laundryUsesCurrentSundayDuringWeek() {
        val planner = HouseholdPlanner(AppState.initial(), LocalDate.of(2027, 1, 6))
        val laundry = planner.tasks().first { it.kind == TaskKind.LAUNDRY }
        assertEquals(anchor, laundry.occurrence)
    }

    @Test
    fun bathRotationAdvancesWeekly() {
        val expectations = listOf(
            anchor to 0,
            anchor.plusWeeks(1) to 1,
            anchor.plusWeeks(2) to 2,
            anchor.plusWeeks(3) to 3,
            anchor.plusWeeks(4) to 0
        )
        expectations.forEach { (date, personId) ->
            val bath = HouseholdPlanner(AppState.initial(), date).tasks().first { it.kind == TaskKind.BATH }
            assertEquals(personId, bath.personId)
            assertEquals(date, bath.occurrence)
        }
    }

    @Test
    fun bathCompletionKeepsDoneUntilNextWeek() {
        val planner = HouseholdPlanner(AppState.initial(), anchor)
        val updated = planner.complete(personTask(planner, TaskKind.BATH, 0))
        val afterCompletion = HouseholdPlanner(updated, anchor)
        assertTrue(personTask(afterCompletion, TaskKind.BATH, 0).completed)
        assertEquals("Nächster Termin: 10.01.2027", personTask(afterCompletion, TaskKind.BATH, 0).dateText)
        val nextWeek = HouseholdPlanner(updated, anchor.plusWeeks(1))
        assertFalse(personTask(nextWeek, TaskKind.BATH, 1).completed)
    }

    @Test
    fun dishwasherRotatesAfterEachCompletion() {
        var planner = HouseholdPlanner(AppState.initial(), anchor)
        val first = planner.tasks().first { it.kind == TaskKind.DISHWASTER }
        assertEquals(0, first.personId)
        var updated = planner.complete(first)
        assertEquals(1, updated.dishwasherCurrentPersonId)
        assertEquals(0, updated.dishwasherLastCompletedPersonId)
        planner = HouseholdPlanner(updated, anchor)
        val second = planner.tasks().first { it.kind == TaskKind.DISHWASTER }
        assertEquals(1, second.personId)
        assertEquals("Jeremy", second.lastCompletedPersonName)
        updated = planner.complete(second)
        assertEquals(2, updated.dishwasherCurrentPersonId)
        assertEquals(1, updated.dishwasherLastCompletedPersonId)
    }

    @Test
    fun customRotationStartIsUsed() {
        val state = AppState.initial().copy(
            bathRotationStart = 2,
            dishwasherRotationStart = 3,
            dishwasherCurrentPersonId = 3
        )
        val planner = HouseholdPlanner(state, anchor)
        assertEquals(2, planner.tasks().first { it.kind == TaskKind.BATH }.personId)
        assertEquals(3, planner.tasks().first { it.kind == TaskKind.DISHWASTER }.personId)
    }

    @Test
    fun dishwasherIsFirstAndOnlyOneFieldIsShown() {
        val tasks = HouseholdPlanner(AppState.initial(), anchor).tasks()
        assertEquals(TaskKind.DISHWASTER, tasks.first().kind)
        assertEquals(1, tasks.count { it.kind == TaskKind.DISHWASTER })
        val current = tasks.first { it.kind == TaskKind.DISHWASTER }
        assertTrue(current.canComplete)
        assertEquals(1, current.coveragePersonId)
    }

    @Test
    fun bedsAreLast() {
        val tasks = HouseholdPlanner(AppState.initial(), anchor).tasks()
        assertTrue(tasks.takeLast(4).all { it.kind == TaskKind.BED })
    }

    @Test
    fun nextPersonCanTakeOverAndOwnerGetsLaterTask() {
        val state = AppState.initial().copy(dishwasherCurrentPersonId = 1)
        val planner = HouseholdPlanner(state, anchor)
        val current = planner.tasks().first { it.kind == TaskKind.DISHWASTER }
        assertEquals(1, current.personId)
        assertEquals(2, current.coveragePersonId)
        var updated = planner.complete(current, current.coveragePersonId!!)
        assertEquals(3, updated.dishwasherCurrentPersonId)
        assertEquals(2, updated.dishwasherLastCompletedPersonId)
        val afterCompletion = HouseholdPlanner(updated, anchor)
        val currentAfterCompletion = afterCompletion.tasks().first { it.kind == TaskKind.DISHWASTER }
        assertEquals(3, currentAfterCompletion.personId)
        assertEquals("Lucy", currentAfterCompletion.lastCompletedPersonName)
        repeat(2) {
            val nextPlanner = HouseholdPlanner(updated, anchor)
            updated = nextPlanner.complete(nextPlanner.tasks().first { it.kind == TaskKind.DISHWASTER })
        }
        val laterTask = HouseholdPlanner(updated, anchor).tasks().first { it.kind == TaskKind.DISHWASTER }
        assertEquals(1, laterTask.personId)
        assertTrue(laterTask.canComplete)
    }

    @Test
    fun feedbackMessagesMatchTaskKind() {
        val tasks = HouseholdPlanner(AppState.initial(), anchor).tasks()
        assertEquals("Danke das du dich an den Haushaltsaufgaben beteiligst 😊", tasks.first { it.kind == TaskKind.DISHWASTER }.feedbackText)
        assertEquals("Danke das du dich an den Haushaltsaufgaben beteiligst 😊", tasks.first { it.kind == TaskKind.BATH }.feedbackText)
        assertEquals("super gemacht 👍", tasks.first { it.kind == TaskKind.LAUNDRY }.feedbackText)
        assertEquals("super gemacht 👍", tasks.first { it.kind == TaskKind.BED }.feedbackText)
    }

    private fun personTask(planner: HouseholdPlanner, kind: TaskKind, personId: Int): TaskView =
        planner.tasks().first { it.kind == kind && it.personId == personId }
}
