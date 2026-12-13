#if (${PACKAGE_NAME} && ${PACKAGE_NAME} != "")package ${PACKAGE_NAME};

#end
import org.jspecify.annotations.NullMarked;

#parse("File Header.java")
@NullMarked
public class ${NAME} extends RuntimeException {
  public ${NAME}(String message) {
    super(message);
  }
}
