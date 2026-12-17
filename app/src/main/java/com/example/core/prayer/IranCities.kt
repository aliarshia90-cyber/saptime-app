package com.example.core.prayer

data class IranCity(
  val id: String,
  val nameFa: String,
  val latitude: Double,
  val longitude: Double,
)

object IranCities {
  val all: List<IranCity> =
    listOf(
      IranCity("tehran", "تهران", 35.6892, 51.3890),
      IranCity("mashhad", "مشهد", 36.2605, 59.6168),
      IranCity("isfahan", "اصفهان", 32.6546, 51.6680),
      IranCity("shiraz", "شیراز", 29.5918, 52.5837),
      IranCity("tabriz", "تبریز", 38.0962, 46.2738),
      IranCity("qom", "قم", 34.6416, 50.8746),
      IranCity("ahvaz", "اهواز", 31.3183, 48.6706),
      IranCity("karaj", "کرج", 35.8400, 50.9391),
      IranCity("kermanshah", "کرمانشاه", 34.3142, 47.0650),
      IranCity("rasht", "رشت", 37.2808, 49.5832),
      IranCity("kerman", "کرمان", 30.2839, 57.0834),
      IranCity("yazd", "یزد", 31.8974, 54.3569),
      IranCity("urmia", "ارومیه", 37.5527, 45.0761),
      IranCity("bandar_abbas", "بندرعباس", 27.1865, 56.2808),
      IranCity("sari", "ساری", 36.5633, 53.0601),
      IranCity("zahedan", "زاهدان", 29.4963, 60.8629),
      IranCity("hamedan", "همدان", 34.7982, 48.5146),
      IranCity("ardabil", "اردبیل", 38.2498, 48.2933),
      IranCity("qazvin", "قزوین", 36.2688, 50.0041),
      IranCity("gorgan", "گرگان", 36.8427, 54.4439),
      IranCity("sanandaj", "سنندج", 35.3219, 46.9862),
      IranCity("khorramabad", "خرم‌آباد", 33.4878, 48.3558),
      IranCity("arak", "اراک", 34.0954, 49.7013),
      IranCity("bushehr", "بوشهر", 28.9234, 50.8203),
      IranCity("bojnurd", "بجنورد", 37.4747, 57.3290),
      IranCity("birjand", "بیرجند", 32.8663, 59.2211),
      IranCity("ilam", "ایلام", 33.6374, 46.4227),
      IranCity("shahrekord", "شهرکرد", 32.3256, 50.8644),
      IranCity("yasuj", "یاسوج", 30.6682, 51.5880),
      IranCity("semnan", "سمنان", 35.5729, 53.3971),
      IranCity("zanjan", "زنجان", 36.6736, 48.4787),
    )

  fun findById(id: String): IranCity = all.firstOrNull { it.id == id } ?: all.first()
}
