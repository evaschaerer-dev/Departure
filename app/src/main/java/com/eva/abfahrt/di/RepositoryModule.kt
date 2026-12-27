package com.eva.abfahrt.di

import com.eva.abfahrt.data.local.BoardCacheDao
import com.eva.abfahrt.data.local.FavoriteDao
import com.eva.abfahrt.data.remote.TransportApi
import com.eva.abfahrt.data.repo.DepartureRepositoryImpl
import com.eva.abfahrt.data.repo.FavoritesRepositoryImpl
import com.eva.abfahrt.data.repo.JourneyRepositoryImpl
import com.eva.abfahrt.data.repo.StationRepositoryImpl
import com.eva.abfahrt.domain.DepartureRepository
import com.eva.abfahrt.domain.FavoritesRepository
import com.eva.abfahrt.domain.JourneyRepository
import com.eva.abfahrt.domain.StationRepository
import org.koin.dsl.module

val repositoryModule = module {

    // Gebunden an das Interface, nicht an die Impl: Wer `DepartureRepository`
    // anfordert, bekommt die Implementierung, ohne sie zu kennen.
    single<DepartureRepository> {
        DepartureRepositoryImpl(api = get<TransportApi>(), cache = get<BoardCacheDao>())
    }

    single<StationRepository> {
        StationRepositoryImpl(api = get<TransportApi>())
    }

    single<FavoritesRepository> {
        FavoritesRepositoryImpl(dao = get<FavoriteDao>())
    }

    single<JourneyRepository> {
        JourneyRepositoryImpl(api = get<TransportApi>())
    }
}
