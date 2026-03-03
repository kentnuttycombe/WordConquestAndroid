package com.wordconquest.quest

import com.wordconquest.game.AiDifficulty
import com.wordconquest.game.DEFAULT_BOARD_SIZE
import com.wordconquest.game.DEFAULT_TURNS_EACH

data class QuestEnemy(
    val id: String,
    val name: String,
    val imageAsset: String,   // path in assets/characters/
    val difficulty: String,   // "easy" | "medium" | "expert"
    val power: String,        // power id (matches web version)
    val desc: String,
    val boardSize: Int = DEFAULT_BOARD_SIZE,
    val turns: Int = DEFAULT_TURNS_EACH,
    val aiTurns: Int = turns, // AI turn count (Hippo has double)
    val aiDiff: AiDifficulty = AiDifficulty.MEDIUM
)

val ALL_ENEMIES: List<QuestEnemy> = listOf(
    QuestEnemy(
        id = "goat", name = "Goofy Goat",
        imageAsset = "characters/Goofy Goat.jpg",
        difficulty = "easy", power = "none",
        desc = "No special power",
        boardSize = 9, turns = 5,
        aiDiff = AiDifficulty.EASY
    ),
    QuestEnemy(
        id = "flamingo", name = "Foolish Flamingo",
        imageAsset = "characters/Foolish Flamingo.jpg",
        difficulty = "easy", power = "shortwords",
        desc = "Both players limited to 3-letter words",
        boardSize = 10, turns = 7,
        aiDiff = AiDifficulty.EASY
    ),
    QuestEnemy(
        id = "hippo", name = "Hip Hop Hippo",
        imageAsset = "characters/Hip Hop Hippo.jpg",
        difficulty = "easy", power = "doubleturn",
        desc = "Plays twice between each of your turns",
        boardSize = 10, turns = 5, aiTurns = 10,
        aiDiff = AiDifficulty.EASY
    ),
    QuestEnemy(
        id = "duck", name = "Dastardly Duck",
        imageAsset = "characters/Dastardly Duck.jpg",
        difficulty = "easy", power = "headstart",
        desc = "Starts with 20% of the board already claimed",
        aiDiff = AiDifficulty.EASY
    ),
    QuestEnemy(
        id = "snake", name = "Sneaky Snake",
        imageAsset = "characters/Sneaky Snake.jpg",
        difficulty = "medium", power = "stealth",
        desc = "All territory is hidden until the game ends",
        boardSize = 11, turns = 7,
        aiDiff = AiDifficulty.MEDIUM
    ),
    QuestEnemy(
        id = "raccoon", name = "Rowdy Raccoon",
        imageAsset = "characters/Rowdy Raccoon.jpg",
        difficulty = "medium", power = "shakeup",
        desc = "Scrambles the board every 2 turns",
        aiDiff = AiDifficulty.MEDIUM
    ),
    QuestEnemy(
        id = "turtle", name = "Tenacious Turtle",
        imageAsset = "characters/Tenacious Turtle.jpg",
        difficulty = "medium", power = "superstrength",
        desc = "Captures all territory at maximum strength",
        boardSize = 9, turns = 5,
        aiDiff = AiDifficulty.MEDIUM
    ),
    QuestEnemy(
        id = "squirrel", name = "Stretchy Squirrel",
        imageAsset = "characters/Stretchy Squirrel.jpg",
        difficulty = "medium", power = "range",
        desc = "Can stretch up to 7 tiles between letters",
        aiDiff = AiDifficulty.MEDIUM
    ),
    QuestEnemy(
        id = "condor", name = "Conceited Condor",
        imageAsset = "characters/Conceited Condor.jpg",
        difficulty = "medium", power = "selfobsessed",
        desc = "Only letters from his name appear on the board",
        boardSize = 12, turns = 8,
        aiDiff = AiDifficulty.EXPERT
    ),
    QuestEnemy(
        id = "rhino", name = "Restless Rhino",
        imageAsset = "characters/Restless Rhino.jpg",
        difficulty = "medium", power = "impatience",
        desc = "You only have 15 seconds per turn",
        boardSize = 10, turns = 7,
        aiDiff = AiDifficulty.MEDIUM
    ),
    QuestEnemy(
        id = "newt", name = "Nerdy Newt",
        imageAsset = "characters/nerdy newt.jpg",
        difficulty = "medium", power = "numbers",
        desc = "Only words that spell out numbers are valid",
        boardSize = 10, turns = 5,
        aiDiff = AiDifficulty.EASY
    ),
    QuestEnemy(
        id = "panda", name = "Petty Panda",
        imageAsset = "characters/Petty Panda.jpg",
        difficulty = "expert", power = "splitboard",
        desc = "Board is split: each player uses their own half",
        boardSize = 12,
        aiDiff = AiDifficulty.EXPERT
    ),
    QuestEnemy(
        id = "dog", name = "Decisive Dog",
        imageAsset = "characters/Decisive Dog.jpg",
        difficulty = "expert", power = "decisive",
        desc = "Letter selections are permanent — invalid words lose your turn",
        boardSize = 9, turns = 4,
        aiDiff = AiDifficulty.MEDIUM
    ),
    QuestEnemy(
        id = "possum", name = "Pushy Possum",
        imageAsset = "characters/Pushy Possum.jpg",
        difficulty = "expert", power = "shove",
        desc = "Shoves the board, pushing tiles away",
        boardSize = 12, turns = 8,
        aiDiff = AiDifficulty.EXPERT
    ),
    QuestEnemy(
        id = "penguin", name = "Professor Penguin",
        imageAsset = "characters/Professor Penguin.jpg",
        difficulty = "expert", power = "science",
        desc = "Only plays scientific terms (6+ letters)",
        aiDiff = AiDifficulty.EXPERT
    ),
    QuestEnemy(
        id = "walrus", name = "Wizardly Walrus",
        imageAsset = "characters/Wizardly Walrus.jpg",
        difficulty = "expert", power = "spells",
        desc = "Casts 3 powerful spells during battle",
        aiDiff = AiDifficulty.EXPERT
    )
)
