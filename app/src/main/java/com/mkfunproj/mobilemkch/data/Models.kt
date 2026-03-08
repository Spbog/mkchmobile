package com.mkfunproj.mobilemkch.data

import kotlinx.serialization.Serializable

@Serializable
data class Board(
    val code: String,
    val description: String
)

@Serializable
data class ThreadItem(
    val id: Int,
    val title: String,
    val text: String,
    val creation: String,
    val board: String,
    val rating: Int? = null,
    val pinned: Boolean? = null,
    val files: List<String> = emptyList()
)

@Serializable
data class ThreadDetail(
    val id: Int,
    val creation: String,
    val title: String,
    val text: String,
    val board: String,
    val files: List<String> = emptyList()
)

@Serializable
data class Comment(
    val id: Int,
    val text: String,
    val creation: String,
    val files: List<String> = emptyList(),
    val author_code: String? = null
)

@Serializable
data class FavoriteThread(
    val id: Int,
    val title: String,
    val board: String,
    val boardDescription: String,
    val addedDate: Long
)


