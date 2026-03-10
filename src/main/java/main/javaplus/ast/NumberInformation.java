package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Objects;

@Getter
@Setter
@ToString
public class NumberInformation extends Expression{

    private double value;
    private NumberType type;

    public NumberInformation(Location location, double value, NumberType type) {
        super(location);
        this.value = value;
        this.type = type;
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NumberInformation number = (NumberInformation) o;
        return Double.compare(value, number.value) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("number",()->{
            pp.terminal(String.valueOf(value));
        });
    }

    // stupid lombok
    public NumberType getType() {
        return type;
    }

    public void setType(NumberType type) {
        this.type = type;
    }


}
