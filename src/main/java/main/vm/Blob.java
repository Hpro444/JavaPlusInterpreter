package main.java.main.vm;

import java.util.ArrayList;
import java.util.List;

// blob needs to have constantTable type <Object> because we could have Int, Boolean, Char, Double...
public record Blob(List<Instruction> code, List<Object> constantTable) {

    public Blob() {
        this(new ArrayList<>(), new ArrayList<>());
    }

    public int addInsn(Instruction instruction) {
        var newInsnIp = code().size();
        code().add(instruction);
        return newInsnIp;
    }
}
