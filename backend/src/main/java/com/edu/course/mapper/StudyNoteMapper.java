package com.edu.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.edu.course.entity.StudyNote;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StudyNoteMapper extends BaseMapper<StudyNote> {
}