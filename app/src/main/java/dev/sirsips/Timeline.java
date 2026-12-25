package dev.sirsips;
final class Timeline {
    final String id;
    final long first;
    final Plan plan;
    final int index;
    Timeline(String id,long first,Plan plan,int index){
        this.id=id;this.first=first;this.plan=plan;this.index=index;
    }
    boolean active(){return !id.isEmpty()&&index>=0&&index<plan.total;}
    long due(){return plan.at(first,index);}
    String token(){return active()?id+"."+index:"";}
    boolean accepts(String key){return active()&&token().equals(key);}
    Timeline advance(long now,boolean fired){
        int n=index+(fired?1:0);
        while(n<plan.total&&plan.at(first,n)<=now)n++;
        return new Timeline(id,first,plan,n);
    }
}
