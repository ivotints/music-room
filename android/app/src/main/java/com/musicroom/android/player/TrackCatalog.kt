package com.musicroom.android.player

data class Track(
    val title: String,
    val artist: String,
    val filename: String,
)

object TrackCatalog {
    val tracks = listOf(
        Track(
            title = "Fur Elise",
            artist = "Ludwig van Beethoven",
            filename = "Fur_Elise.ogg",
        ),
        Track(
            title = "La Marseillaise",
            artist = "Claude Joseph Rouget de Lisle",
            filename = "La_Marseillaise.ogg",
        ),
        Track(
            title = "Bright Night",
            artist = "Little Glass Men",
            filename = "Little_Glass_Men_-_09_-_Bright_Night_020617_L2.ogg",
        ),
        Track(
            title = "Moonlight Sonata",
            artist = "Ludwig van Beethoven",
            filename = "Ludwig_van_Beethoven_-_sonata_no._14_in_c_sharp_minor_'moonlight',_op._27_no._2_-_i._adagio_sostenuto.ogg",
        ),
        Track(
            title = "Clair de Lune",
            artist = "Claude Debussy",
            filename = "Moonlight_-_Clair_de_Lune_(As_the_rememberance_of_Sir_Debussy.ogg",
        ),
        Track(
            title = "Eine kleine Nachtmusik",
            artist = "Wolfgang Amadeus Mozart",
            filename = "Mozart_-_Eine_kleine_Nachtmusik_-_1._Allegro.ogg",
        ),
    )
}
