package com.moatab.app.ui.taskcreate

/** 새 작업을 이만큼 저장할 때마다 전면 광고를 한 번 띄운다. 그래서 첫 작업 뒤에는 뜨지 않는다. */
internal const val SAVES_PER_AD = 3

/** 지금까지 [newSaves] 번째 새 작업을 저장했을 때 광고를 띄울지. */
internal fun showsAdAfterSave(newSaves: Int): Boolean = newSaves > 0 && newSaves % SAVES_PER_AD == 0
