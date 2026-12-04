package com.example.model

import androidx.compose.ui.graphics.Color

data class AmazonHomeSection(
    val id: String,
    val title: String,
    val playlistIds: List<String>
)

data class AmazonPlaylistVisual(
    val gradientStart: Color,
    val gradientEnd: Color,
    val badge: String? = null,
    val artistsCaption: String
)

/**
 * Curated Home sections & unified Mega Playlists.
 * All year-wise playlists (80s, 90s, 2000s, 2010s, 2020s) are merged into ONE Mega Playlist
 * per language/category under the "All Playlists" section (first 50 songs, endless pagination).
 */
object AmazonPlaylistsCatalog {

    // Section: My Frequent Plays
    val MY_FREQUENT_PLAYS = MegaPlaylistSpec(
        id = "amazon_my_frequent_plays",
        title = "My Frequent Plays",
        subtitle = "Your top replayed songs & Telugu favorites",
        language = "Telugu",
        queries = listOf(
            "telugu hits",
            "tollywood hits anirudh",
            "telugu super hits",
            "telugu melody hits",
            "latest telugu hits",
            "telugu blockbuster hits"
        )
    )

    val MY_TOP_SONGS_2026 = MegaPlaylistSpec(
        id = "amazon_my_top_songs_2026",
        title = "My Top Songs 2026",
        subtitle = "Your 2026 chart-toppers & most played",
        language = "Telugu",
        queries = listOf(
            "latest telugu hits",
            "tollywood hits anirudh",
            "telugu trending hits",
            "hindi fresh hits",
            "telugu super hits",
            "tollywood blockbuster hits"
        )
    )

    val TOP_TELUGU = MegaPlaylistSpec(
        id = "amazon_top_telugu",
        title = "Top Telugu",
        subtitle = "Anirudh Ravichander, Thaman S, Devi Sri Prasad...",
        language = "Telugu",
        queries = listOf(
            "telugu hits",
            "telugu super hits",
            "latest telugu hits",
            "tollywood blockbuster hits",
            "telugu melody hits",
            "telugu mass hits"
        )
    )

    // Unified Category Mega Playlists (ONE each: Thaman, DSP, Retro, Party)
    val THAMAN_DANCE_MIX = MegaPlaylistSpec(
        id = "amazon_thaman_dance_mix",
        title = "Thaman S Dance Mix",
        subtitle = "Thaman S, Vagdevi, Sri Krishna, Ram Miriyala...",
        language = "Telugu",
        queries = listOf(
            "thaman dance hits",
            "thaman s telugu hits",
            "thaman super hits",
            "thaman melody hits",
            "thaman mass songs",
            "thaman blockbuster telugu"
        )
    )

    val DSP_DANCE_MIX = MegaPlaylistSpec(
        id = "amazon_dsp_dance_mix",
        title = "DSP Dance Mix",
        subtitle = "Devi Sri Prasad, Sagar, Mamta Sharma, Indravathi...",
        language = "Telugu",
        queries = listOf(
            "dsp dance hits",
            "devi sri prasad telugu hits",
            "dsp super hits telugu",
            "dsp melody hits",
            "dsp mass telugu songs",
            "devi sri prasad blockbuster"
        )
    )

    val TOLLYWOOD_HOUSE_PARTY = MegaPlaylistSpec(
        id = "amazon_tollywood_house_party",
        title = "Tollywood House Party",
        subtitle = "Bheems Ceciroleo, DSP, Thaman S, Ram Miriyala...",
        language = "Telugu",
        queries = listOf(
            "tollywood party hits",
            "tollywood dance party",
            "telugu party super hits",
            "bheems ceciroleo hits",
            "telugu dance hits",
            "telugu mass dance songs"
        )
    )

    val PAKKA_FLOW = MegaPlaylistSpec(
        id = "amazon_pakka_flow",
        title = "Pakka Flow",
        subtitle = "Anirudh Ravichander, Thaman S, DSP, Nakash Aziz...",
        language = "Telugu",
        queries = listOf(
            "telugu mass hits",
            "tollywood mass beats",
            "telugu high energy hits",
            "tollywood party hits",
            "telugu folk mass songs",
            "telugu dance hits"
        )
    )

    // Eternal Classics (Merged Retro into ONE playlist - no separate 80s/90s playlists)
    val NTR_SAVITRI_HITS = MegaPlaylistSpec(
        id = "amazon_ntr_savitri_hits",
        title = "N. T. Rama Rao & Savitri Hits",
        subtitle = "Ghantasala, P. Susheela, S. Janaki, Pendyala...",
        language = "Telugu",
        queries = listOf(
            "ntr savitri telugu hits",
            "ghantasala telugu hits",
            "p susheela old telugu hits",
            "old telugu classic hits",
            "telugu evergreen old songs",
            "s janaki old telugu hits"
        )
    )

    val RETRO_TELUGU_HITS = MegaPlaylistSpec(
        id = "amazon_retro_sad_telugu",
        title = "Retro Hits: Telugu",
        subtitle = "S. P. Balasubrahmanyam, Ilaiyaraaja, P. Susheela, S. Janaki...",
        language = "Telugu",
        queries = listOf(
            "telugu retro sad spb",
            "spb telugu hits",
            "ilayaraja telugu evergreen hits",
            "telugu old melody hits",
            "telugu evergreen old songs",
            "old telugu super hits"
        )
    )

    // Your Frequent Plays & Ultra HD Playlists
    val ULTRA_HD_TOLLYWOOD = MegaPlaylistSpec(
        id = "amazon_ultra_hd_tollywood",
        title = "Ultra HD Tollywood",
        subtitle = "Anirudh Ravichander, Thaman S, Sid Sriram...",
        language = "Telugu",
        queries = listOf(
            "tollywood hits anirudh",
            "anirudh telugu hits",
            "telugu blockbuster hits",
            "sid sriram telugu hits",
            "telugu super hits",
            "latest telugu hits"
        )
    )

    val AREREY_VAANA = MegaPlaylistSpec(
        id = "amazon_arerey_vaana",
        title = "Arerey Vaana!",
        subtitle = "Rahul Nambiar, Saindhavi, Mickey J Meyer...",
        language = "Telugu",
        queries = listOf(
            "arerey vaana telugu",
            "telugu rain melody hits",
            "mickey j meyer telugu hits",
            "telugu romantic melody hits",
            "telugu monsoon songs",
            "telugu soothing melodies"
        )
    )

    val CLEANING = MegaPlaylistSpec(
        id = "amazon_cleaning",
        title = "Cleaning...",
        subtitle = "Upbeat Telugu, Feel-Good Pop, Breezy Grooves...",
        language = "Telugu",
        queries = listOf(
            "telugu feel good hits",
            "telugu breezy melody hits",
            "telugu happy songs",
            "tollywood peppy hits",
            "telugu energetic melodies",
            "telugu pop hits"
        )
    )

    val ULTRA_HD_KOLLYWOOD = MegaPlaylistSpec(
        id = "amazon_ultra_hd_kollywood",
        title = "Ultra HD Kollywood",
        subtitle = "Sid Sriram, Anirudh Ravichander, A. R. Rahman...",
        language = "Tamil",
        queries = listOf(
            "kollywood hits sid sriram",
            "anirudh tamil hits",
            "tamil super hits",
            "ar rahman tamil hits",
            "tamil melody hits",
            "latest tamil hits"
        )
    )

    val ULTRA_HD_LOFI = MegaPlaylistSpec(
        id = "amazon_ultra_hd_lofi",
        title = "Ultra HD Lofi",
        subtitle = "Telugu Lofi, Hindi Lofi, Midnight Slowed Beats...",
        language = "Telugu",
        queries = listOf(
            "telugu lofi hits",
            "hindi lofi hits",
            "lofi chill bollywood",
            "telugu slowed reverb",
            "indian lofi beats",
            "chill melody telugu"
        )
    )

    // Hot Playlists
    val FRESH_HINDI = MegaPlaylistSpec(
        id = "amazon_fresh_hindi",
        title = "Fresh Hindi",
        subtitle = "Sachin-Jigar, Arijit Singh, Pritam, Vishal Mishra...",
        language = "Hindi",
        queries = listOf(
            "hindi fresh hits",
            "arijit singh latest hits",
            "sachin jigar hindi hits",
            "latest hindi hits",
            "bollywood trending hits",
            "hindi super hits"
        )
    )

    val BLACK_CAT_ENERGY = MegaPlaylistSpec(
        id = "amazon_black_cat_energy",
        title = "black cat energy",
        subtitle = "ROSALÍA, Billie Eilish, The Weeknd, Dua Lipa...",
        language = "English",
        queries = listOf(
            "rosalia hits",
            "the weeknd hits",
            "billie eilish hits",
            "dua lipa hits",
            "english pop hits",
            "english dance hits"
        )
    )

    // Trending Playlists (Year-wise 2010s playlists removed and merged into Telugu All Time Hits & Tollywood House Party)
    val SOUNDCHECK_TELUGU = MegaPlaylistSpec(
        id = "amazon_soundcheck_telugu",
        title = "Soundcheck: Telugu",
        subtitle = "Hesham Abdul Wahab, Anirudh, Sid Sriram...",
        language = "Telugu",
        queries = listOf(
            "latest telugu hits",
            "telugu trending songs",
            "hesham abdul wahab telugu",
            "telugu indie hits",
            "new telugu cinema songs",
            "telugu private hits"
        )
    )

    val FULLY_TOLLY = MegaPlaylistSpec(
        id = "amazon_fully_tolly",
        title = "Fully Tolly",
        subtitle = "Allu Arjun, Prabhas, Jr NTR, Mahesh Babu Hits...",
        language = "Telugu",
        queries = listOf(
            "tollywood blockbuster hits",
            "allu arjun telugu hits",
            "prabhas telugu hits",
            "jr ntr telugu hits",
            "mahesh babu telugu hits",
            "telugu mass cinema hits"
        )
    )

    val FRESH_TELUGU = MegaPlaylistSpec(
        id = "amazon_fresh_telugu",
        title = "Fresh Telugu",
        subtitle = "Brand New Telugu Releases & Chartbusters...",
        language = "Telugu",
        queries = listOf(
            "fresh telugu songs",
            "latest telugu hits",
            "new telugu releases",
            "telugu new melody songs",
            "telugu blockbuster hits",
            "telugu super hits"
        )
    )

    val SHOT_RA_MAMA = MegaPlaylistSpec(
        id = "amazon_shot_ra_mama",
        title = "Shot ra mama!",
        subtitle = "Mass Folk, Teenmaar, Celebrations & Beats...",
        language = "Telugu",
        queries = listOf(
            "telugu mass folk hits",
            "telugu teenmaar songs",
            "bheems ceciroleo mass hits",
            "tollywood party hits",
            "telugu mass beats",
            "telugu celebration hits"
        )
    )

    // Section: Your 2026 Delivered
    val YOUR_2026_DELIVERED = MegaPlaylistSpec(
        id = "amazon_2026_delivered",
        title = "Your 2026 Delivered",
        subtitle = "It's time! Your year in music is here.",
        language = "Telugu",
        queries = listOf(
            "tollywood hits anirudh",
            "telugu super hits",
            "thaman dance hits",
            "dsp dance hits",
            "hindi fresh hits",
            "telugu evergreen songs"
        )
    )

    val UNIQUE_SPECS: List<MegaPlaylistSpec> = listOf(
        MY_FREQUENT_PLAYS,
        MY_TOP_SONGS_2026,
        TOP_TELUGU,
        THAMAN_DANCE_MIX,
        DSP_DANCE_MIX,
        TOLLYWOOD_HOUSE_PARTY,
        PAKKA_FLOW,
        NTR_SAVITRI_HITS,
        RETRO_TELUGU_HITS,
        ULTRA_HD_TOLLYWOOD,
        AREREY_VAANA,
        CLEANING,
        ULTRA_HD_KOLLYWOOD,
        ULTRA_HD_LOFI,
        FRESH_HINDI,
        BLACK_CAT_ENERGY,
        SOUNDCHECK_TELUGU,
        FULLY_TOLLY,
        FRESH_TELUGU,
        SHOT_RA_MAMA,
        YOUR_2026_DELIVERED
    )

    /**
     * All unified Mega Playlists in ONE "All Playlists" section on Home,
     * followed by the remaining non-year-wise curated sections (zero separate year-wise playlists).
     */
    val HOME_SECTIONS: List<AmazonHomeSection> = listOf(
        AmazonHomeSection(
            id = "sec_all_playlists",
            title = "All Playlists",
            playlistIds = listOf(
                MegaPlaylistsCatalog.TELUGU.id,
                MegaPlaylistsCatalog.HINDI.id,
                MegaPlaylistsCatalog.TAMIL.id,
                THAMAN_DANCE_MIX.id,
                DSP_DANCE_MIX.id,
                RETRO_TELUGU_HITS.id,
                TOLLYWOOD_HOUSE_PARTY.id
            )
        ),
        AmazonHomeSection(
            id = "sec_my_frequent_plays",
            title = "My Frequent Plays",
            playlistIds = listOf(
                MY_FREQUENT_PLAYS.id,
                MY_TOP_SONGS_2026.id,
                TOP_TELUGU.id
            )
        ),
        AmazonHomeSection(
            id = "sec_stay_upbeat",
            title = "Stay Upbeat",
            playlistIds = listOf(
                THAMAN_DANCE_MIX.id,
                DSP_DANCE_MIX.id,
                TOLLYWOOD_HOUSE_PARTY.id,
                PAKKA_FLOW.id
            )
        ),
        AmazonHomeSection(
            id = "sec_eternal_classics",
            title = "Eternal Classics",
            playlistIds = listOf(
                NTR_SAVITRI_HITS.id,
                RETRO_TELUGU_HITS.id
            )
        ),
        AmazonHomeSection(
            id = "sec_your_frequent_plays",
            title = "Your Frequent Plays",
            playlistIds = listOf(
                ULTRA_HD_TOLLYWOOD.id,
                AREREY_VAANA.id,
                CLEANING.id
            )
        ),
        AmazonHomeSection(
            id = "sec_ultra_hd_playlists",
            title = "Ultra HD Playlists",
            playlistIds = listOf(
                ULTRA_HD_TOLLYWOOD.id,
                ULTRA_HD_KOLLYWOOD.id,
                ULTRA_HD_LOFI.id
            )
        ),
        AmazonHomeSection(
            id = "sec_hot_playlists",
            title = "Hot Playlists",
            playlistIds = listOf(
                FRESH_HINDI.id,
                BLACK_CAT_ENERGY.id,
                TOP_TELUGU.id
            )
        ),
        AmazonHomeSection(
            id = "sec_trending_playlists",
            title = "Trending Playlists",
            playlistIds = listOf(
                SOUNDCHECK_TELUGU.id,
                FULLY_TOLLY.id,
                FRESH_TELUGU.id,
                SHOT_RA_MAMA.id
            )
        )
    )

    val PERSONALIZED_IDS: Set<String> = setOf(
        MY_FREQUENT_PLAYS.id,
        MY_TOP_SONGS_2026.id,
        YOUR_2026_DELIVERED.id
    )

    fun findSpecById(id: String): MegaPlaylistSpec? =
        UNIQUE_SPECS.find { it.id == id } ?: MegaPlaylistsCatalog.findById(id)

    fun visualFor(playlistId: String): AmazonPlaylistVisual = when (playlistId) {
        MegaPlaylistsCatalog.TELUGU.id -> AmazonPlaylistVisual(Color(0xFF1DB954), Color(0xFF0A3D1F), "ALL TIME", "2000s • 2010s • 2020s • Old & New Telugu Hits")
        MegaPlaylistsCatalog.HINDI.id -> AmazonPlaylistVisual(Color(0xFFEA580C), Color(0xFF6B200B), "ALL TIME", "All Years Best Hindi Super Hits")
        MegaPlaylistsCatalog.TAMIL.id -> AmazonPlaylistVisual(Color(0xFF9333EA), Color(0xFF3E126B), "ALL TIME", "All Years Best Tamil Super Hits")
        MegaPlaylistsCatalog.ENGLISH.id -> AmazonPlaylistVisual(Color(0xFF0284C7), Color(0xFF0B3A57), "ALL TIME", "All Years Best English Hits")
        MY_FREQUENT_PLAYS.id -> AmazonPlaylistVisual(Color(0xFF00B4D8), Color(0xFF03045E), "FREQUENT", MY_FREQUENT_PLAYS.subtitle)
        MY_TOP_SONGS_2026.id -> AmazonPlaylistVisual(Color(0xFF7B2CBF), Color(0xFF240046), "2026 TOP", MY_TOP_SONGS_2026.subtitle)
        TOP_TELUGU.id -> AmazonPlaylistVisual(Color(0xFF00C9A7), Color(0xFF063A3B), "TOP 50", TOP_TELUGU.subtitle)
        THAMAN_DANCE_MIX.id -> AmazonPlaylistVisual(Color(0xFFFF5E00), Color(0xFF4A0E0E), "DANCE MIX", THAMAN_DANCE_MIX.subtitle)
        DSP_DANCE_MIX.id -> AmazonPlaylistVisual(Color(0xFFE11D48), Color(0xFF4C0519), "DANCE MIX", DSP_DANCE_MIX.subtitle)
        TOLLYWOOD_HOUSE_PARTY.id -> AmazonPlaylistVisual(Color(0xFFCCFF00), Color(0xFF0A2A12), "PARTY", TOLLYWOOD_HOUSE_PARTY.subtitle)
        PAKKA_FLOW.id -> AmazonPlaylistVisual(Color(0xFFF59E0B), Color(0xFF451A03), "MASS", PAKKA_FLOW.subtitle)
        NTR_SAVITRI_HITS.id -> AmazonPlaylistVisual(Color(0xFFB45309), Color(0xFF29160A), "CLASSICS", NTR_SAVITRI_HITS.subtitle)
        RETRO_TELUGU_HITS.id -> AmazonPlaylistVisual(Color(0xFF3B82F6), Color(0xFF0F172A), "RETRO", RETRO_TELUGU_HITS.subtitle)
        ULTRA_HD_TOLLYWOOD.id -> AmazonPlaylistVisual(Color(0xFF06B6D4), Color(0xFF083344), "ULTRA HD", ULTRA_HD_TOLLYWOOD.subtitle)
        AREREY_VAANA.id -> AmazonPlaylistVisual(Color(0xFF0EA5E9), Color(0xFF0C4A6E), "MONSOON", AREREY_VAANA.subtitle)
        CLEANING.id -> AmazonPlaylistVisual(Color(0xFF10B981), Color(0xFF064E3B), "FEEL GOOD", CLEANING.subtitle)
        ULTRA_HD_KOLLYWOOD.id -> AmazonPlaylistVisual(Color(0xFF00FF88), Color(0xFF052E16), "ULTRA HD", ULTRA_HD_KOLLYWOOD.subtitle)
        ULTRA_HD_LOFI.id -> AmazonPlaylistVisual(Color(0xFF6366F1), Color(0xFF1E1B4B), "ULTRA HD", ULTRA_HD_LOFI.subtitle)
        FRESH_HINDI.id -> AmazonPlaylistVisual(Color(0xFFF97316), Color(0xFF431407), "FRESH", FRESH_HINDI.subtitle)
        BLACK_CAT_ENERGY.id -> AmazonPlaylistVisual(Color(0xFF52525B), Color(0xFF09090B), "HOT", BLACK_CAT_ENERGY.subtitle)
        SOUNDCHECK_TELUGU.id -> AmazonPlaylistVisual(Color(0xFF14B8A6), Color(0xFF042F2E), "SOUNDCHECK", SOUNDCHECK_TELUGU.subtitle)
        FULLY_TOLLY.id -> AmazonPlaylistVisual(Color(0xFFEF4444), Color(0xFF450A0A), "BLOCKBUSTER", FULLY_TOLLY.subtitle)
        FRESH_TELUGU.id -> AmazonPlaylistVisual(Color(0xFF22C55E), Color(0xFF052E16), "FRESH", FRESH_TELUGU.subtitle)
        SHOT_RA_MAMA.id -> AmazonPlaylistVisual(Color(0xFFEAB308), Color(0xFF422006), "TEENMAAR", SHOT_RA_MAMA.subtitle)
        YOUR_2026_DELIVERED.id -> AmazonPlaylistVisual(Color(0xFFCCFF00), Color(0xFF062C1B), "2026 DELIVERED", YOUR_2026_DELIVERED.subtitle)
        else -> AmazonPlaylistVisual(Color(0xFF1DB954), Color(0xFF0A3D1F), null, "All Time Hits • 320kbps")
    }
}
