package com.galaxy.common.core.exception;

/**
 * 自定义异常
 *
 * @author zhitan
 */
public class BusinessException extends RuntimeException
{
    private static final long serialVersionUID = 1L;

    private Integer code;

    private String message;

    public BusinessException(String message)
    {
        this.message = message;
    }

    public BusinessException(Integer code, String message)
    {
        this.message = message;
        this.code = code;
    }

    public BusinessException(String message, Throwable e)
    {
        super(message, e);
        this.message = message;
    }

    @Override
    public String getMessage()
    {
        return message;
    }

    public Integer getCode()
    {
        return code;
    }
}
