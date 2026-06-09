package com.nari.cap.config;

import cn.hutool.core.convert.Convert;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 全局异常处理器
 * 
 * @author sgepri
 */
@RestControllerAdvice
public class GlobalExceptionHandler
{
//    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
//
//    /**
//     * 判断是否为新API请求
//     */
//    private boolean isApiRequest() {
//        String uri = ServletUtils.getRequest().getRequestURI();
//        return uri.contains("/server/");
//    }
//
//
//    /**
//     * 权限校验异常
//     */
//    @ExceptionHandler(AccessDeniedException.class)
//    public Object handleAccessDeniedException(AccessDeniedException e, HttpServletRequest request)
//    {
//        String requestURI = request.getRequestURI();
//        log.error("请求地址'{}',权限校验失败'{}'", requestURI, e.getMessage());
//        return isApiRequest()
//                ? ApiResult.error("没有权限，请联系管理员授权")
//                : AjaxResult.error("没有权限，请联系管理员授权");
//    }
//
//    /**
//     * 请求方式不支持
//     */
//    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
//    public Object handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e,
//            HttpServletRequest request)
//    {
//        String requestURI = request.getRequestURI();
//        log.error("请求地址'{}',不支持'{}'请求", requestURI, e.getMethod());
//        return isApiRequest()
//                ? ApiResult.error(e.getMessage())
//                : AjaxResult.error(e.getMessage());
//    }
//
//    /**
//     * 业务异常
//     */
//    @ExceptionHandler(ServiceException.class)
//    public Object handleServiceException(ServiceException e, HttpServletRequest request)
//    {
//        log.error(e.getMessage(), e);
//        Integer code = e.getCode();
//        if (StringUtils.isNotNull(code)) {
//            return isApiRequest()
//                    ? new ApiResult<>(code, e.getMessage())
//                    : new AjaxResult(code, e.getMessage());
//        } else {
//            return isApiRequest()
//                    ? ApiResult.error(e.getMessage())
//                    : AjaxResult.error(e.getMessage());
//        }
//    }
//
//    /**
//     * 请求路径中缺少必需的路径变量
//     */
//    @ExceptionHandler(MissingPathVariableException.class)
//    public Object handleMissingPathVariableException(MissingPathVariableException e, HttpServletRequest request)
//    {
//        String requestURI = request.getRequestURI();
//        log.error("请求路径中缺少必需的路径变量'{}',发生系统异常.", requestURI, e);
//        String message = String.format("请求路径中缺少必需的路径变量[%s]", e.getVariableName());
//        return isApiRequest()
//                ? ApiResult.error(message)
//                : AjaxResult.error(message);
//    }
//
//    /**
//     * 请求参数类型不匹配
//     */
//    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
//    public Object handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e, HttpServletRequest request)
//    {
//        String requestURI = request.getRequestURI();
//        String value = Convert.toStr(e.getValue());
//        if (StringUtils.isNotEmpty(value))
//        {
//            value = EscapeUtil.clean(value);
//        }
//        log.error("请求参数类型不匹配'{}',发生系统异常.", requestURI, e);
//        String message = String.format("请求参数类型不匹配，参数[%s]要求类型为：'%s'，但输入值为：'%s'", e.getName(), e.getRequiredType().getName(), value);
//        return isApiRequest()
//                ? ApiResult.error(message)
//                : AjaxResult.error(message);
//    }
//
//    /**
//     * 拦截未知的运行时异常
//     */
//    @ExceptionHandler(RuntimeException.class)
//    public Object handleRuntimeException(RuntimeException e, HttpServletRequest request)
//    {
//        String requestURI = request.getRequestURI();
//        log.error("请求地址'{}',发生未知异常.", requestURI, e);
//        return isApiRequest()
//                ? ApiResult.error(e.getMessage())
//                : AjaxResult.error(e.getMessage());
//    }
//
//    /**
//     * 处理 IOException（包括客户端断开连接）
//     */
//    @ExceptionHandler(IOException.class)
//    public Object handleIOException(IOException e, HttpServletRequest request)
//    {
//        String message = e.getMessage();
//        // 判断是否为客户端断开连接（断开的管道）
//        if (message != null && (message.contains("断开的管道") || message.contains("Broken pipe"))) {
//            // 客户端主动断开，属于正常情况，无需记录错误日志
//            log.debug("客户端连接已断开: {}", request.getRequestURI());
//            return null; // 返回 null，不发送响应（因为客户端已断开）
//        }
//        // 其他 IO 异常按系统异常处理
//        log.error("请求地址'{}',发生IO异常.", request.getRequestURI(), e);
//        return isApiRequest()
//                ? ApiResult.error("服务器IO错误，请联系管理员")
//                : AjaxResult.error("服务器IO错误，请联系管理员");
//    }
//
//    /**
//     * 系统异常
//     */
//    @ExceptionHandler(Exception.class)
//    public Object handleException(Exception e)
//    {
//        log.error("系统异常：", e);
//        return isApiRequest()
//                ? ApiResult.error("服务器错误，请联系管理员")
//                : AjaxResult.error("服务器错误，请联系管理员");
//    }
//
//    /**
//     * 自定义验证异常
//     */
//    @ExceptionHandler(BindException.class)
//    public Object handleBindException(BindException e)
//    {
//        log.error(e.getMessage(), e);
//        String message = e.getAllErrors().get(0).getDefaultMessage();
//        return isApiRequest()
//                ? ApiResult.error(message)
//                : AjaxResult.error(message);
//    }
//
//    /**
//     * 自定义验证异常
//     */
//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    public Object handleMethodArgumentNotValidException(MethodArgumentNotValidException e)
//    {
//        log.error(e.getMessage(), e);
//        String message = e.getBindingResult().getFieldError().getDefaultMessage();
//        return isApiRequest()
//                ? ApiResult.error(message)
//                : AjaxResult.error(message);
//    }
//
//
//    /**
//     * 数据完整性校验异常
//     */
//    @ExceptionHandler(DataIntegrityViolationException.class)
//    @ResponseBody
//    public ApiResult handleDataIntegrityViolationException(DataIntegrityViolationException ex, HttpServletRequest request) {
//        Throwable rootCause = ExceptionUtils.getRootCause(ex);
//        if (rootCause instanceof SQLException) {
//            SQLException sqlException = (SQLException) rootCause;
//            int errorCode = sqlException.getErrorCode();
//
//            if (errorCode == 1062) { // MySQL 唯一性约束冲突错误码
//                String errorMessage = sqlException.getMessage();
//                String conflictField = parseConflictField(errorMessage);
//
//                if (conflictField != null) {
//                    return ApiResult.error("字段 " + conflictField + " 已存在，请修改后重试");
//                } else {
//                    return ApiResult.error("字段已存在，请修改后重试");
//                }
//            }
//        }
//
//        log.error("请求地址'{}', 数据完整性校验失败", request.getRequestURI());
//        return ApiResult.error("数据完整性校验失败，请检查输入");
//    }
//
//    private String parseConflictField(String errorMessage) {
//        Pattern pattern = Pattern.compile("Duplicate entry '.*?' for key '(.*?)'");
//        Matcher matcher = pattern.matcher(errorMessage);
//        if (matcher.find()) {
//            return matcher.group(1); // 返回唯一键名称
//        }
//        return null;
//    }

}
