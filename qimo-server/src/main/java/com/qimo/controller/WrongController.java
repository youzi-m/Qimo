package com.qimo.controller;

import com.qimo.common.result.PageResult;
import com.qimo.common.result.Result;
import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.vo.WrongLibraryVO;
import com.qimo.service.WrongService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 错题本接口。 */
@RestController
@RequestMapping("/wrong")
public class WrongController {

    @Autowired
    private WrongService wrongService;

    /** 7.1 错题库列表，支持名称与创建日期筛选。 */
    @GetMapping("/libraries")
    public Result<PageResult<WrongLibraryVO>> listWrongLibraries(
            @ModelAttribute LibraryQueryDTO dto) {
        return Result.success(wrongService.listWrongLibraries(dto));
    }

    /** 7.5 错题总数，供侧栏徽标使用。 */
    @GetMapping("/total")
    public Result<Map<String, Long>> countWrongQuestions() {
        return Result.success(Map.of("count", wrongService.countWrongQuestions()));
    }
}
