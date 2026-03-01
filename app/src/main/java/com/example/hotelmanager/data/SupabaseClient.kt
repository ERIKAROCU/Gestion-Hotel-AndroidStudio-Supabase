package com.example.hotelmanager.data

import com.example.hotelmanager.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth // <--- ESTE ERA EL ERROR (Auth en vez de GoTrue)
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.serializer.KotlinXSerializer

object SupabaseClient {
    val client = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_KEY
    ) {
        defaultSerializer = KotlinXSerializer()

        install(Auth)
        install(Functions)
        install(Postgrest) {
            defaultSchema = "hotel_schema"
        }
    }
}