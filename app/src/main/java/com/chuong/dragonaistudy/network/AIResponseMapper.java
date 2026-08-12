package com.chuong.dragonaistudy.network;

import com.chuong.dragonaistudy.model.StudyBlock;
import java.util.List;

public interface AIResponseMapper {
    List<StudyBlock> parseResponse(String rawResponse);
}
