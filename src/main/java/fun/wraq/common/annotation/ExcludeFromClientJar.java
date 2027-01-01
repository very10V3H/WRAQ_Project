package fun.wraq.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 使用 -PclientJar=true 打包时，排除此类及其内部类。
 * 使用前需确认客户端保留的代码和配置不会加载这些类。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.CLASS)
public @interface ExcludeFromClientJar {
}
