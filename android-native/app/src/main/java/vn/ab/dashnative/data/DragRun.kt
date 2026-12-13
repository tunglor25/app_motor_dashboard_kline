package vn.ab.dashnative.data

// 1 diem du lieu trong duong cong tang toc, ghi lai suot qua trinh chay.
data class DragSample(
    val timeMs: Long,
    val speedKmh: Int,
    val rpm: Int,
)

// Ket qua 1 lan do gia toc. to40Ms/to60Ms/to100mMs = null neu chua dat toi
// moc do (vd nha ga som truoc khi qua 60km/h).
data class DragRun(
    val id: String,
    val timestamp: Long,
    val to40Ms: Long?,
    val to60Ms: Long?,
    val to100mMs: Long?,
    val samples: List<DragSample>,
)
