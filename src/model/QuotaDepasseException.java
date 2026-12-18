package model;

public class QuotaDepasseException extends BoxNetException {
    private static final long serialVersionUID = 1L;
    private final String adresseMac;
    private final double consommationMO;
    private final double quotaMoMax;

    public QuotaDepasseException (String adresseMac,double consommationMO,double quotaMoMax,String message){
        super(message);
        this.adresseMac= adresseMac;
        this.consommationMO= consommationMO;
        this.quotaMoMax= quotaMoMax;
    }
    public QuotaDepasseException (String adresseMac,double consommationMO,double quotaMoMax,String message,Throwable cause){
        super(message,cause);
        this.adresseMac= adresseMac;
        this.consommationMO= consommationMO;
        this.quotaMoMax= quotaMoMax;
    }
    public double getConsommationMO(){
        return consommationMO;
    }
    public double getQuotaMoMax(){
        return quotaMoMax;
    }
    public String getAdresseMac(){
        return adresseMac;
    }
}
