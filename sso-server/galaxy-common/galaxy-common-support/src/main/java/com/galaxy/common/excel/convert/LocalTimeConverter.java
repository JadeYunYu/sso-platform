package com.galaxy.common.excel.convert;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import com.galaxy.common.core.service.DictService;
import com.galaxy.common.core.utils.SpringUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.excel.annotation.ExcelDictFormat;
import com.galaxy.common.excel.utils.ExcelUtil;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import cn.idev.excel.converters.Converter;
import cn.idev.excel.metadata.GlobalConfiguration;
import cn.idev.excel.metadata.data.CellData;
import cn.idev.excel.metadata.data.ReadCellData;
import cn.idev.excel.metadata.data.WriteCellData;
import cn.idev.excel.metadata.property.ExcelContentProperty;

/**  
 * 
 * @author liyy
 * @date 2026-02-28 09:14:07
*/
public class LocalTimeConverter implements Converter<LocalTime> {
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public Class<LocalTime> supportJavaTypeKey() {
        return LocalTime.class;
    }
    
    @Override
    public LocalTime convertToJavaData(ReadCellData<?> cellData, ExcelContentProperty contentProperty, GlobalConfiguration globalConfiguration) {
    	String stringValue = cellData.getStringValue();
        if (StringUtils.isEmpty(stringValue)) {
            return null;
        }
        return LocalTime.parse(stringValue, TIME_FORMATTER);
    }

    @Override
    public WriteCellData<String> convertToExcelData(LocalTime value, ExcelContentProperty contentProperty, GlobalConfiguration globalConfiguration) {
    	 if (value == null) {
             return new WriteCellData<>("");
         }
         return new WriteCellData<>(value.format(TIME_FORMATTER));
    }
    
}