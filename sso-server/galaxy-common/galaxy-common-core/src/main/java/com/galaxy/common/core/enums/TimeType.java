package com.galaxy.common.core.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TimeType {

  /**
   * 实时
   */
  LIVE,
  /**
   * 小时
   */
  HOUR,
  /**
   * 天
   */
  DAY,
  /**
   * 月
   */
  MONTH,
  /**
   * 年
   */
  YEAR,
  /**
   * 季度
   */
  QUARTER,
    /**
     * 十五分钟
      */
  FIFTWEEN,
    /**
     * 半小时
     */
  HALF_HOUR,
    /**
     * 班次
     */
  SHIFT;


  public static TimeType getTimeType(String timeCode){
      for (TimeType value : values()) {
          if (value.name().equals(timeCode)) {
              return value;
          }
      }
      throw new RuntimeException("'TimeType' not found By " + timeCode);
  }
}
