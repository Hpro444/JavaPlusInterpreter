package main.java.main.javaplus.ast;

/** A special node indicating an error occurred.  */
public final class ErrorExpr extends Expression {
    String message;
    protected ErrorExpr(Location location,String message) {
        super(location);
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
	pp.terminal("error"+ message);
    }
}
