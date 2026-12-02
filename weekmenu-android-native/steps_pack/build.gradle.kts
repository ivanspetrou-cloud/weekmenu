// Картинки шагов рецептов — отдельный пакет ресурсов Google Play.
// install-time: ставится вместе с приложением и работает без интернета, но не раздувает основную часть (лимит 200 МБ).
plugins { id("com.android.asset-pack") }

assetPack {
    packName.set("steps_pack")
    dynamicDelivery { deliveryType.set("install-time") }
}
