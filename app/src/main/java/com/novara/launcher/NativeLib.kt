package com.novara.launcher

object NativeLib {
    init {
        System.loadLibrary("novara")
    }

    external fun halo(): String
}
