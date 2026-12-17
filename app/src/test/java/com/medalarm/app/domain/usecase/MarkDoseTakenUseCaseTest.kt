package com.medalarm.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.MedicationUnit
import com.medalarm.app.domain.repository.DoseLogRepository
import com.medalarm.app.domain.repository.MedicationRepository
import com.medalarm.app.domain.repository.StockAdjustResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class MarkDoseTakenUseCaseTest {

    private val now = Instant.parse("2025-05-01T09:00:00Z")

    @Test
    fun `routine marks taken without adjusting stock or firing low stock`() = runTest {
        val medRepo = mockk<MedicationRepository>(relaxed = true)
        val doseRepo = mockk<DoseLogRepository>(relaxed = true)
        val routine = Medication(
            id = 10,
            name = "Drink water",
            itemKind = ItemKind.ROUTINE,
            unit = MedicationUnit.OTHER,
            dosageAmount = 1f,
            iconKey = "water",
            startDate = LocalDate.parse("2025-05-01"),
            createdAt = now,
            updatedAt = now
        )
        val log = DoseLog(
            id = 99,
            medicationId = 10,
            scheduleId = 1,
            scheduledAt = now,
            status = DoseStatus.PENDING,
            dosageAmountSnapshot = 1f,
            unitSnapshot = MedicationUnit.OTHER
        )
        coEvery { doseRepo.get(99) } returns log
        coEvery { medRepo.get(10) } returns routine

        val useCase = MarkDoseTakenUseCase(medRepo, doseRepo)
        val result = useCase(99, at = now)

        assertThat(result.crossedThreshold).isFalse()
        assertThat(result.medication).isEqualTo(routine)
        coVerify(exactly = 1) { doseRepo.markTaken(99, now) }
        coVerify(exactly = 0) { medRepo.adjustStock(any(), any()) }
        coVerify(exactly = 0) { medRepo.markLowStockNotified(any()) }
    }

    @Test
    fun `medication adjusts stock and flags low stock when threshold crossed`() = runTest {
        val medRepo = mockk<MedicationRepository>(relaxed = true)
        val doseRepo = mockk<DoseLogRepository>(relaxed = true)
        val med = Medication(
            id = 5,
            name = "Aspirin",
            itemKind = ItemKind.MEDICATION,
            unit = MedicationUnit.TABLET,
            dosageAmount = 1f,
            startDate = LocalDate.parse("2025-05-01"),
            stockAmount = 5f,
            stockThreshold = 5f,
            createdAt = now,
            updatedAt = now
        )
        val log = DoseLog(
            id = 42,
            medicationId = 5,
            scheduleId = 1,
            scheduledAt = now,
            status = DoseStatus.PENDING,
            dosageAmountSnapshot = 1f,
            unitSnapshot = MedicationUnit.TABLET
        )
        coEvery { doseRepo.get(42) } returns log
        coEvery { medRepo.get(5) } returns med
        coEvery { medRepo.adjustStock(5, 1f) } returns StockAdjustResult(5f, crossedThreshold = true)

        val useCase = MarkDoseTakenUseCase(medRepo, doseRepo)
        val result = useCase(42, at = now)

        assertThat(result.crossedThreshold).isTrue()
        assertThat(result.medication).isEqualTo(med)
        coVerify(exactly = 1) { doseRepo.markTaken(42, now) }
        coVerify(exactly = 1) { medRepo.adjustStock(5, 1f) }
        coVerify(exactly = 1) { medRepo.markLowStockNotified(5) }
    }
}
