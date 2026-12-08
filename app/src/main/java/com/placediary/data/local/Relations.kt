package com.placediary.data.local

import androidx.room.Embedded
import androidx.room.Relation

/** Một check-in cùng địa điểm, ảnh, tác giả và nhóm (nếu có). */
data class CheckInDetail(
    @Embedded val checkIn: CheckInEntity,
    @Relation(parentColumn = "placeId", entityColumn = "id")
    val place: PlaceEntity?,
    @Relation(parentColumn = "id", entityColumn = "checkInId")
    val photos: List<CheckInPhotoEntity>,
    @Relation(parentColumn = "userId", entityColumn = "id")
    val author: ProfileEntity?,
    @Relation(parentColumn = "groupId", entityColumn = "id")
    val group: GroupEntity?,
) {
    val sortedPhotos: List<CheckInPhotoEntity> get() = photos.sortedBy { it.position }
}

data class GroupWithCount(
    @Embedded val group: GroupEntity,
    val memberCount: Int,
    val placeCount: Int,
)

data class MemberWithProfile(
    @Embedded val member: GroupMemberEntity,
    @Relation(parentColumn = "userId", entityColumn = "id")
    val profile: ProfileEntity?,
)
