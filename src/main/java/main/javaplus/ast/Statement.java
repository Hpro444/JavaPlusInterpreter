package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;
import main.javaplus.ast.Location;
import main.javaplus.ast.Tree;

@Getter
@Setter
// Base class for all statements
public abstract class Statement extends Tree {

    public Statement(Location location) {
        super(location);        // Location: Stores the position in the source code where this declaration occurs (used for debugging and error reporting).
    }

}
