package at.lohnknechte.knechtpedia

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
