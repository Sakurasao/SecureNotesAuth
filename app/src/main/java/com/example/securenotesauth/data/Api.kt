package com.example.securenotesauth.data

import kotlinx.serialization.Serializable
import retrofit2.http.*

@Serializable data class AuthBody(val email: String, val password: String, val nama: String = "")
@Serializable data class RefreshBody(val refresh: String)
@Serializable data class Session(val access: String, val refresh: String, val nama: String)
@Serializable data class Note(val id: Int = 0, val judul: String, val isi: String, val waktu: Long = 0)
@Serializable data class Msg(val message: String)

@Serializable data class Profile(val nama: String, val email: String, val password: String = "")
@Serializable data class PassBody(val password: String, val baru: String)

interface Api {
    @GET("profile") suspend fun profile(): Profile
    @PUT("profile") suspend fun updateProfile(@Body p: Profile): Profile
    @PUT("password") suspend fun password(@Body b: PassBody): Session
    @POST("refresh") suspend fun refresh(@Body b: RefreshBody): Session
    @POST("login") suspend fun login(@Body b: AuthBody): Session
    @POST("register") suspend fun register(@Body b: AuthBody): Session
    @POST("logout") suspend fun logout(): Msg
    @GET("notes") suspend fun notes(): List<Note>
    @POST("notes") suspend fun add(@Body n: Note): Msg
    @PUT("notes/{id}") suspend fun edit(@Path("id") id: Int, @Body n: Note): Msg
    @DELETE("notes/{id}") suspend fun delete(@Path("id") id: Int): Msg
}
