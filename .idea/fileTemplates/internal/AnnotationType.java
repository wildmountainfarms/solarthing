#if (${PACKAGE_NAME} && ${PACKAGE_NAME} != "")package ${PACKAGE_NAME};

#end
import org.jspecify.annotations.NullMarked;

#parse("File Header.java")
@NullMarked
public @interface ${NAME} {
}
