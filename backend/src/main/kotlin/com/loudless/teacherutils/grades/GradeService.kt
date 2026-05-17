package com.loudless.teacherutils.grades

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import com.loudless.teacherutils.models.Student
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.ceil

class GradeUploadValidationException(message: String) : IllegalArgumentException(message)

object GradeService {
    private val LOGGER = LoggerFactory.getLogger(GradeService::class.java)

    private const val ONE = 0.96
    private const val TWO = 0.81
    private const val THREE = 0.66
    private const val FOUR = 0.5
    private const val FIVE = 0.25

    fun readFileAndWriteToStream(
        array: ByteArray,
        maxPoints: Float,
        maxRows: Int,
        outputStream: ByteArrayOutputStream
    ) {
        LOGGER.info("Processing grade CSV upload")
        val students = readStudents(array, maxPoints, maxRows)
        createGradeOverviewHtml(students, maxPoints, outputStream)
        LOGGER.info("Processed grade CSV with {} rows", students.size)
    }

    fun readFileAndWriteCsvToStream(
        array: ByteArray,
        maxPoints: Float,
        maxRows: Int,
        outputStream: ByteArrayOutputStream
    ) {
        LOGGER.info("Processing grade CSV upload for CSV output")
        val students = readStudents(array, maxPoints, maxRows)
        val csv = students.joinToString(separator = "\n", postfix = "\n") { student ->
            "${escapeCsvField(student.name)};${student.gradeLabel};${student.gradePoints}"
        }
        outputStream.write(csv.toByteArray(Charsets.UTF_8))
        LOGGER.info("Processed grade CSV output with {} rows", students.size)
    }

    private fun readStudents(array: ByteArray, maxPoints: Float, maxRows: Int): List<Student> {
        val rows = csvReader().readAll(ByteArrayInputStream(array))
        if (rows.isEmpty()) {
            throw GradeUploadValidationException("CSV file is empty")
        }
        if (rows.size > maxRows) {
            throw GradeUploadValidationException("CSV file contains more than $maxRows rows")
        }

        return rows.mapIndexed { index, row ->
            val rowNumber = index + 1
            if (row.size < 2) {
                throw GradeUploadValidationException("Row $rowNumber must contain a name and score")
            }
            val name = row[0].trim()
            if (name.isEmpty()) {
                throw GradeUploadValidationException("Row $rowNumber contains an empty student name")
            }
            val score = parseDecimal(row[1])
            if (score == null || !score.isFinite() || score < 0) {
                throw GradeUploadValidationException("Row $rowNumber contains an invalid score")
            }
            val grade = calcPoints(maxPoints, score)
            val gradeLabel = formatGradeLabel(maxPoints, score, grade)
            Student(name, score, grade, gradeLabel, calcGradePoints(grade, gradeLabel))
        }
    }

    private fun calcGradePoints(grade: Int, gradeLabel: String): Int {
        if (grade == 6) return 0

        val plusPoints = (6 - grade) * 3
        return when {
            gradeLabel.endsWith("+") -> plusPoints
            gradeLabel.endsWith("-") -> plusPoints - 2
            else -> plusPoints - 1
        }
    }

    private fun calcPoints(maxPoints: Float, points: Float): Int {
        val onePoints = ceil(maxPoints * ONE) - 0.5f
        val twoPoints = ceil(maxPoints * TWO) - 0.5f
        val threePoints = ceil(maxPoints * THREE) - 0.5f
        val fourPoints = ceil(maxPoints * FOUR) - 0.5f
        val fivePoints = ceil(maxPoints * FIVE) - 0.5f
        if (points >= onePoints) { return 1 }
        if (points >= twoPoints) { return 2 }
        if (points >= threePoints) { return 3 }
        if (points >= fourPoints) { return 4 }
        if (points >= fivePoints) { return 5 }
        return 6
    }

    private fun formatGradeLabel(maxPoints: Float, points: Float, grade: Int): String {
        val gradeRange = gradeRange(maxPoints, grade) ?: return grade.toString()
        if (points.isSameScore(gradeRange.upper)) {
            return "$grade+"
        }

        if (points.isSameScore(gradeRange.lower)) {
            return "$grade-"
        }

        return grade.toString()
    }

    private fun gradeRange(maxPoints: Float, grade: Int): GradeRange? {
        val lower = when (grade) {
            1 -> gradeThreshold(maxPoints, ONE)
            2 -> gradeThreshold(maxPoints, TWO)
            3 -> gradeThreshold(maxPoints, THREE)
            4 -> gradeThreshold(maxPoints, FOUR)
            5 -> gradeThreshold(maxPoints, FIVE)
            6 -> 0.0f
            else -> return null
        }
        val upper = when (grade) {
            1 -> maxPoints
            2 -> gradeThreshold(maxPoints, ONE) - 0.5f
            3 -> gradeThreshold(maxPoints, TWO) - 0.5f
            4 -> gradeThreshold(maxPoints, THREE) - 0.5f
            5 -> gradeThreshold(maxPoints, FOUR) - 0.5f
            6 -> gradeThreshold(maxPoints, FIVE) - 0.5f
            else -> return null
        }
        return GradeRange(lower, upper)
    }

    private fun gradeThreshold(maxPoints: Float, percentage: Double): Float = ceil(maxPoints * percentage).toFloat() - 0.5f

    private fun createGradeOverviewHtml(students: List<Student>, maxPoints: Float, byteArrayOutputStream: ByteArrayOutputStream) {
        val studentsByPoints = students.groupBy { it.points }
        val html = GradeReportRenderer.render(
            GradeReport(
                pointRows = generatePointRows(maxPoints, studentsByPoints),
                distribution = createGradeDistribution(students),
                scaleRows = createGradeScale(maxPoints),
            ),
        )
        byteArrayOutputStream.write(html.toByteArray(Charsets.UTF_8))
    }

    private fun generatePointRows(maxPoints: Float, studentsByPoints: Map<Float, List<Student>>): List<PointRow> {
        val lowestDisplayedPoints = (studentsByPoints.keys.minOrNull() ?: 0.0f) - 1.0f
        val halfPointRows = generateSequence(0.0f) { it + 0.5f }
            .takeWhile { it <= maxPoints }
            .toSet()
        val allPoints = (halfPointRows + studentsByPoints.keys + maxPoints)
            .filter { it >= lowestDisplayedPoints && it >= 0 && it <= maxPoints }
            .distinct()
            .sortedDescending()

        var previousGrade: Int? = null
        return allPoints.map { points ->
            val grade = calcPoints(maxPoints, points)
            val gradeMarker = if (grade != previousGrade) grade.toString() else ""
            previousGrade = grade
            PointRow(
                grade = grade,
                gradeMarker = gradeMarker,
                points = formatNumber(points),
                students = studentsByPoints.getOrDefault(points, emptyList()).map { it.name },
            )
        }
    }

    private fun createGradeDistribution(students: List<Student>): GradeDistribution {
        val counts = (1..6).map { grade -> students.count { it.grade == grade } }
        val average = students.map { it.grade }.average()
        return GradeDistribution(counts, formatNumber(average.toFloat()))
    }

    private fun createGradeScale(maxPoints: Float): List<GradeScaleRow> {
        val ranges = createPointRanges(maxPoints)
        val percentages = listOf("100 - 96", "95 - 81", "80 - 66", "65 - 50", "49 - 25", "24 - 0")
        return (1..6).map { grade ->
            GradeScaleRow(grade, ranges[grade - 1], percentages[grade - 1])
        }
    }

    private fun createPointRanges(maxPoints: Float): List<String> {
        val lowerBounds = listOf(ONE, TWO, THREE, FOUR, FIVE).map { percentage ->
            ceil(maxPoints * percentage).toFloat()
        }
        val ranges = lowerBounds + 0f
        val upperBounds = listOf(maxPoints) + lowerBounds.map { it - 1f }
        return ranges.zip(upperBounds).map { (lower, upper) ->
            "${formatNumber(upper)} - ${formatNumber(lower)}"
        }
    }

    private fun formatNumber(number: Float): String {
        val wholeNumber = number.toInt()
        return if (number == wholeNumber.toFloat()) {
            wholeNumber.toString()
        } else {
            number.toString().replace('.', ',')
        }
    }

    private fun Float.isSameScore(other: Float): Boolean = kotlin.math.abs(this - other) < 0.0001f

    fun parseDecimal(value: String): Float? = value.trim().replace(',', '.').toFloatOrNull()

    private fun csvReader() = csvReader() {
        delimiter = ';'
        charset = "UTF-8"
    }

    private fun escapeCsvField(value: String): String {
        val needsEscaping = value.any { it == ';' || it == '"' || it == '\r' || it == '\n' }
        if (!needsEscaping) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }
}

data class PointRow(
    val grade: Int,
    val gradeMarker: String,
    val points: String,
    val students: List<String>,
)

data class GradeDistribution(
    val counts: List<Int>,
    val average: String,
)

data class GradeScaleRow(
    val grade: Int,
    val points: String,
    val percentage: String,
)

private data class GradeRange(
    val lower: Float,
    val upper: Float,
)
