package com.estebancoloradogonzalez.sonus.core.data.id3

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import org.jaudiotagger.tag.Tag
import org.jaudiotagger.tag.flac.FlacTag
import org.jaudiotagger.tag.id3.AbstractID3v2Frame
import org.jaudiotagger.tag.id3.AbstractID3v2Tag
import org.jaudiotagger.tag.id3.ID3v22Frame
import org.jaudiotagger.tag.id3.ID3v22Tag
import org.jaudiotagger.tag.id3.ID3v23Frame
import org.jaudiotagger.tag.id3.ID3v24Frame
import org.jaudiotagger.tag.id3.ID3v24Tag
import org.jaudiotagger.tag.id3.framebody.FrameBodyTXXX
import org.jaudiotagger.tag.id3.valuepair.TextEncoding
import org.jaudiotagger.tag.mp4.Mp4Tag
import org.jaudiotagger.tag.mp4.field.Mp4TagReverseDnsField
import org.jaudiotagger.tag.vorbiscomment.VorbisCommentTag

private const val USER_TEXT = "TXXX"
private const val OLD_USER_TEXT = "TXX"
private const val MP4_ID = "----:$MP4_TAG_OWNER:$SONUS_TYPE"

/** Keeps [type] in this tag, or nothing when it is undefined, instead of the one it had (US-046 RN-01, RN-02). */
internal fun Tag.changeSonusType(type: ContentType) {
    when (this) {
        is AbstractID3v2Tag -> changeUserText(type.tagValue)
        is Mp4Tag -> {
            deleteField(MP4_ID)
            type.tagValue?.let { addField(Mp4TagReverseDnsField(MP4_ID, MP4_TAG_OWNER, SONUS_TYPE, it)) }
        }
        is FlacTag -> vorbisCommentTag.changeComment(type.tagValue)
        is VorbisCommentTag -> changeComment(type.tagValue)
        else -> error("The format has no place for the type")
    }
}

private fun VorbisCommentTag.changeComment(value: String?) {
    deleteField(SONUS_TYPE)
    value?.let { addField(createField(SONUS_TYPE, it)) }
}

/** All the texts named by applications are kept together, and the others must stay. */
private fun AbstractID3v2Tag.changeUserText(value: String?) {
    val id = if (this is ID3v22Tag) OLD_USER_TEXT else USER_TEXT
    val others = getFields(id).filterNot { ((it as? AbstractID3v2Frame)?.body as? FrameBodyTXXX).isSonusType() }
    removeFrame(id)
    others.forEach(::addField)
    if (value != null) {
        val frame = newFrame(id)
        frame.body = FrameBodyTXXX(TextEncoding.ISO_8859_1, SONUS_TYPE, value)
        addField(frame)
    }
}

private fun FrameBodyTXXX?.isSonusType(): Boolean = this?.description.equals(SONUS_TYPE, ignoreCase = true)

private fun AbstractID3v2Tag.newFrame(id: String): AbstractID3v2Frame =
    when (this) {
        is ID3v22Tag -> ID3v22Frame(id)
        is ID3v24Tag -> ID3v24Frame(id)
        else -> ID3v23Frame(id)
    }
