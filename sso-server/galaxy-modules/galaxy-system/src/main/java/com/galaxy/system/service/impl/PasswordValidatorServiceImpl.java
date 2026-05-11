package com.galaxy.system.service.impl;

import com.galaxy.common.core.domain.R;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.system.service.IPasswordValidatorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 密码验证服务实现
 *
 * @author galaxy
 */
@Slf4j
@Service
public class PasswordValidatorServiceImpl implements IPasswordValidatorService {

    /**
     * 特殊符号集合
     */
    private static final String SPECIAL_CHAR = "!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~";

    /**
     * 键盘横向连续最小检测个数
     */
    private static final int LIMIT_HORIZONTAL_NUM = 4;

    /**
     * 键盘斜向连续最小检测个数
     */
    private static final int LIMIT_SLOPE_NUM = 3;

    /**
     * 逻辑位置连续最小检测个数（如abc、cba）
     */
    private static final int LIMIT_LOGIC_NUM = 3;

    /**
     * 相邻相同字符最小检测个数（如aaa）
     */
    private static final int LIMIT_SAME_NUM = 3;

    /**
     * 键盘横向方向规则
     */
    private static final String[] KEYBOARD_HORIZONTAL_ARR = {
        "01234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm"
    };

    /**
     * 键盘斜线方向规则
     */
    private static final String[] KEYBOARD_SLOPE_ARR = {
        "1qaz", "2wsx", "3edc", "4rfv", "5tgb", "6yhn", "7ujm", "8ik,", "9ol.", "0p;/",
        "=[;.", "-pl,", "0okm", "9ijn", "8uhb", "7ygv", "6tfc", "5rdx", "4esz"
    };

    /**
     * 常用词库
     */
    private static final List<String> SIMPLE_WORDS = Arrays.asList(
        "admin", "szim", "epicrouter", "password", "grouter", "dare", "root",
        "guest", "user", "success", "mustang", "jordan", "test", "hunter", "jennifer", "batman",
        "thomas", "soccer", "killer", "george", "summer", "hello", "secret", "enter", "cookie", "administrator",
        // 中国网民常用密码
        "xiaoming", "taobao", "iloveyou", "woaini",
        // 国外网民常用密码
        "monkey", "letmein", "trustno1", "dragon", "baseball", "master", "sunshine", "ashley", "bailey", "shadow",
        "superman", "football", "michael", "qazwsx"
    );

    @Override
    public R<Void> validatePassword(String password, String username) {
        if (StringUtils.isEmpty(password)) {
            return R.fail("密码不能为空");
        }

        // 长度检查
        if (password.length() < PASSWORD_MIN_LENGTH) {
            return R.fail("密码长度至少" + PASSWORD_MIN_LENGTH + "位");
        }
        if (password.length() > PASSWORD_MAX_LENGTH) {
            return R.fail("密码长度不能超过" + PASSWORD_MAX_LENGTH + "位");
        }

        // 数字检查
        if (!checkContainDigit(password)) {
            return R.fail("密码必须包含数字");
        }

        // 字母检查（大小写任意一种）
        if (!checkContainCase(password)) {
            return R.fail("密码必须包含字母");
        }

        // 特殊字符检查
        if (!checkContainSpecialChar(password)) {
            return R.fail("密码必须包含特殊符号");
        }

        // 键盘横向连续检查
        if (checkLateralKeyboardSite(password)) {
            return R.fail("密码不能包含键盘横向连续字符（如qwer、asdf）");
        }

        // 键盘斜向连续检查
        if (checkKeyboardSlantSite(password)) {
            return R.fail("密码不能包含键盘斜向连续字符（如qaz、1qaz）");
        }

        // 逻辑位置连续检查（abc、cba）
        if (checkSequentialChars(password)) {
            return R.fail("密码不能包含逻辑连续字符（如abc、cba）");
        }

        // 相邻相同字符检查
        if (checkSequentialSameChars(password)) {
            return R.fail("密码不能包含连续相同字符（如aaa、111）");
        }

        // 常用词库检查
        if (checkSimpleWord(password)) {
            return R.fail("密码不能使用常用弱密码");
        }

        // 用户名包含检查
        if (!checkPasswdAccount(password, username)) {
            return R.fail("密码不能包含账号或账号倒序");
        }

        return R.ok();
    }

    /**
     * 检查密码中是否包含数字
     */
    private boolean checkContainDigit(String password) {
        for (char c : password.toCharArray()) {
            if (Character.isDigit(c)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查密码中是否包含字母（不区分大小写）
     */
    private boolean checkContainCase(String password) {
        for (char c : password.toCharArray()) {
            if (Character.isLetter(c)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查密码中是否包含特殊字符
     */
    private boolean checkContainSpecialChar(String password) {
        for (char c : password.toCharArray()) {
            if (SPECIAL_CHAR.indexOf(c) != -1) {
                return true;
            }
        }
        return false;
    }

    /**
     * 键盘横向连续检测
     */
    private boolean checkLateralKeyboardSite(String password) {
        String lowerPassword = password.toLowerCase();
        int n = lowerPassword.length();

        for (int i = 0; i + LIMIT_HORIZONTAL_NUM <= n; i++) {
            String subStr = lowerPassword.substring(i, i + LIMIT_HORIZONTAL_NUM);
            for (String configStr : KEYBOARD_HORIZONTAL_ARR) {
                String revOrderStr = new StringBuilder(configStr).reverse().toString();
                if (configStr.contains(subStr) || revOrderStr.contains(subStr)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 键盘斜向连续检测
     */
    private boolean checkKeyboardSlantSite(String password) {
        String lowerPassword = password.toLowerCase();
        int n = lowerPassword.length();

        for (int i = 0; i + LIMIT_SLOPE_NUM <= n; i++) {
            String subStr = lowerPassword.substring(i, i + LIMIT_SLOPE_NUM);
            for (String configStr : KEYBOARD_SLOPE_ARR) {
                String revOrderStr = new StringBuilder(configStr).reverse().toString();
                if (configStr.contains(subStr) || revOrderStr.contains(subStr)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 逻辑位置连续检测（abc、cba）
     */
    private boolean checkSequentialChars(String password) {
        String lowerPassword = password.toLowerCase();
        int n = lowerPassword.length();
        char[] pwdCharArr = lowerPassword.toCharArray();

        for (int i = 0; i + LIMIT_LOGIC_NUM <= n; i++) {
            int normalCount = 0;
            int reversedCount = 0;
            for (int j = 0; j < LIMIT_LOGIC_NUM - 1; j++) {
                if (pwdCharArr[i + j + 1] - pwdCharArr[i + j] == 1) {
                    normalCount++;
                    if (normalCount == LIMIT_LOGIC_NUM - 1) {
                        return true;
                    }
                }
                if (pwdCharArr[i + j] - pwdCharArr[i + j + 1] == 1) {
                    reversedCount++;
                    if (reversedCount == LIMIT_LOGIC_NUM - 1) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 相邻相同字符检测（aaa、111）
     */
    private boolean checkSequentialSameChars(String password) {
        int n = password.length();
        char[] pwdCharArr = password.toCharArray();

        for (int i = 0; i + LIMIT_SAME_NUM <= n; i++) {
            int count = 0;
            for (int j = 0; j < LIMIT_SAME_NUM - 1; j++) {
                if (pwdCharArr[i + j] == pwdCharArr[i + j + 1]) {
                    count++;
                    if (count == LIMIT_SAME_NUM - 1) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 常用词库检测
     */
    private boolean checkSimpleWord(String password) {
        return SIMPLE_WORDS.contains(password.toLowerCase());
    }

    /**
     * 检测密码是否包含账号或账号倒序
     */
    private boolean checkPasswdAccount(String password, String account) {
        if (StringUtils.isEmpty(account)) {
            return true;
        }
        String lowerPassword = password.toLowerCase();
        String lowerAccount = account.toLowerCase();
        String reversedAccount = new StringBuilder(lowerAccount).reverse().toString();

        if (lowerPassword.equals(lowerAccount) || lowerPassword.contains(lowerAccount)) {
            return false;
        }
        if (lowerPassword.equals(reversedAccount)) {
            return false;
        }
        return true;
    }

}