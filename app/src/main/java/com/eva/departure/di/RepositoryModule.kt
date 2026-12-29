package com.eva.departure.di

import com.eva.departure.data.local.BoardCacheDao
import com.eva.departure.data.local.FavoriteDao
import com.eva.departure.data.remote.TransportApi
import com.eva.departure.data.repo.DepartureRepositoryImpl
import com.eva.departure.data.repo.FavoritesRepositoryImpl
import com.eva.departure.data.repo.JourneyRepositoryImpl
import com.eva.departure.data.repo.StationRepositoryImpl
import com.eva.departure.domain.DepartureRepository
import com.eva.departure.domain.FavoritesRepository
import com.eva.departure.domain.JourneyRepository
import com.eva.departure.domain.StationRepository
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
