package com.riiick.aolyrics.ui

internal object Weave {
    init { System.loadLibrary("field") }

    external fun weave(numbers: FloatArray, walls: FloatArray, wallCount: Int, texts: FloatArray, textCount: Int, columns: Int, rows: Int, pale: Int, lots: Array<FloatArray>, spots: FloatArray, tints: IntArray): Int
}
