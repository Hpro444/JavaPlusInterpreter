package main.java.main.javaplus.ast;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@EqualsAndHashCode
@AllArgsConstructor
public class BooleanType implements Type {

    @Override
    public String userReadableName() {
        return "boolean";
    }
}
