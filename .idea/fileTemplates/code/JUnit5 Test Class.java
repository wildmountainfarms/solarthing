import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

#parse("File Header.java")
@NullMarked
class ${NAME} {
  ${BODY}
}