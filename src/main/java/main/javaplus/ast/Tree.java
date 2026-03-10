package main.java.main.javaplus.ast;

public abstract class Tree {
    private Location location;

    public Tree(Location location) {
	this.location = location;
    }

    public abstract void prettyPrint(ASTPrettyPrinter pp);

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }
}