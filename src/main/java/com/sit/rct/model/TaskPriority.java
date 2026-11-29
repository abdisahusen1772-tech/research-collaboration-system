package com.sit.rct.model;

public enum TaskPriority {
	 URGENT(1, "Urgent"),
	    HIGH(2, "High"),
	    MEDIUM(3, "Medium"),
	    LOW(4, "Low");

	    private final int rank;
	    private final String label;

	    TaskPriority(int rank, String label) {
	        this.rank = rank;
	        this.label = label;
	    }

	    public int getRank() {
	        return rank;
	    }

	    @Override
	    public String toString() {
	        return label;
	    }
	}

