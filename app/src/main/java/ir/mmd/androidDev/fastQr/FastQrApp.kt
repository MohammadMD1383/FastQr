package ir.mmd.androidDev.fastQr

import android.app.Application
import android.content.Context
import ir.mmd.androidDev.fastQr.data.Stores

class FastQrApp : Application() {
	val stores by lazy { Stores(this) }
}

val Context.stores get() = (applicationContext as FastQrApp).stores
