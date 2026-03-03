package com.wordconquest.game

import androidx.compose.ui.graphics.Color

// ===== Board / cell sizes =====
// CELL_PX: computed at runtime based on screen width; GRID_PX = GRID * CELL_PX
// These are constants used for territory pixel math
const val DEFAULT_BOARD_SIZE = 11
const val MIN_WORD_LENGTH = 3
const val MAX_STRENGTH = 5
const val DEFAULT_MAX_RANGE = 4
const val DEFAULT_TURNS_EACH = 7
const val NEUTRAL_ALPHA = 40

// STR_ALPHA: alpha per strength level 0-5 (matching web version)
val STR_ALPHA = intArrayOf(0, 30, 58, 98, 153, 208)

// ===== Team constants =====
const val TEAM_NONE = 0
const val TEAM_BLUE = 1
const val TEAM_RED = 2
const val TEAM_NEUTRAL = 3

// Team RGB (matching web: TEAM_RGB)
data class TeamRgb(val r: Int, val g: Int, val b: Int)

val TEAM_RGB = mapOf(
    TEAM_BLUE    to TeamRgb(59,  130, 246),
    TEAM_RED     to TeamRgb(239, 68,  68),
    TEAM_NEUTRAL to TeamRgb(168, 85,  247)
)

val TEAM_COLORS = mapOf(
    TEAM_BLUE    to Color(0xFF3B82F6),
    TEAM_RED     to Color(0xFFEF4444),
    TEAM_NEUTRAL to Color(0xFFA855F7)
)

// ===== Letter bag (weighted English frequency — matches web version) =====
const val LETTER_BAG =
    "EEEEEEEEEEEEEE" +
    "TTTTTTTTT" +
    "AAAAAAAA" +
    "OOOOOOOO" +
    "IIIIIIII" +
    "NNNNNNN" +
    "SSSSSS" +
    "RRRRRR" +
    "HHHHHH" +
    "LLLL" +
    "DDDD" +
    "CCC" +
    "UUU" +
    "MMM" +
    "WW" +
    "FF" +
    "GG" +
    "YY" +
    "PP" +
    "BB" +
    "VV" +
    "K" +
    "J" +
    "X" +
    "Q" +
    "Z"

// Conceited Condor letter bag (letters from CONCEITED CONDOR: C,O,N,E,I,T,D,R)
const val CONDOR_LETTERS = "CCCOOONNNEEEIIITTTDDDRRR"

// Nerdy Newt: letters that can spell number words (ONE, TWO, THREE, FOUR, FIVE, SIX, SEVEN, EIGHT, NINE, TEN)
const val NEWT_LETTERS = "ONETWOTHREEFOURFIVSIXEVENGHINPT"

// ===== Number words (Nerdy Newt) =====
val NEWT_NUMBER_WORDS = setOf(
    "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN",
    "ELEVEN", "TWELVE", "THIRTEEN", "FOURTEEN", "FIFTEEN", "SIXTEEN", "SEVENTEEN",
    "EIGHTEEN", "NINETEEN", "TWENTY", "THIRTY", "FORTY", "FIFTY", "SIXTY",
    "SEVENTY", "EIGHTY", "NINETY", "HUNDRED", "THOUSAND", "MILLION", "BILLION"
)

// ===== Tutorial grid (11x11, fixed) =====
val TUTORIAL_GRID: Array<Array<String>> = arrayOf(
    arrayOf("W","O","R","D","A","T","H","E","R","I","N"),
    arrayOf("O","S","E","A","M","A","K","I","N","G","S"),
    arrayOf("L","P","A","Y","C","R","E","A","T","I","V"),
    arrayOf("E","O","L","I","N","E","S","H","A","P","E"),
    arrayOf("S","L","L","G","A","M","E","W","O","R","D"),
    arrayOf("T","A","T","H","E","R","I","T","O","R","Y"),
    arrayOf("R","Y","E","R","U","L","E","S","P","L","A"),
    arrayOf("A","T","E","G","Y","W","I","N","T","U","R"),
    arrayOf("N","S","F","O","R","M","V","I","C","T","O"),
    arrayOf("R","Y","S","C","O","R","E","B","O","A","R"),
    arrayOf("D","S","E","L","E","C","T","L","E","T","S")
)
