package com.example.movillogin.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "feriados")
data class FeriadoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val fecha: String, // dd/MM/yyyy
    val descripcion: String
)
