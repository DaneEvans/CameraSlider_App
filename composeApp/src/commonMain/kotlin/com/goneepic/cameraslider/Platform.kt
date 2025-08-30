package com.goneepic.cameraslider

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform