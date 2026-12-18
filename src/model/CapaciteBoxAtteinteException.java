package model;

public class CapaciteBoxAtteinteException extends BoxNetException {
    private static final long serialVersionUID =1L;
    private final int capaciteMax;
    private final int nombreAppareilsActuels;

    public CapaciteBoxAtteinteException(String message, int capaciteMax, int nombreAppareilsActuels){
        super(message);
        this.capaciteMax=capaciteMax;
        this.nombreAppareilsActuels=nombreAppareilsActuels;
    }
    public CapaciteBoxAtteinteException(String message, int capaciteMax, int nombreAppareilsActuels,Throwable cause){
        super(message,cause);
        this.capaciteMax=capaciteMax;
        this.nombreAppareilsActuels=nombreAppareilsActuels;
    }
    public int getCapaciteMax(){
        return capaciteMax;
    }
    public int getNombreAppareilsActuels(){
        return nombreAppareilsActuels;
    }
}
