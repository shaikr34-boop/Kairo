package dev.sirsips;
import java.util.*;
import static dev.sirsips.Engine.*;
final class Library {
    static final String[] groups={"Study","Work","Wellness","Fitness","Mindfulness","Daily life","Kitchen","Skills"};
    static Routine make(int g,String name,int repeats,Object... data){
        Routine r=new Routine(name,groups[g]);r.repeat=repeats;r.id="preset:"+name;
        for(int i=0;i<data.length;i+=3)r.steps.add(new Step((String)data[i],(Integer)data[i+1],(String)data[i+2],CHIME));
        return r;
    }
    static Routine water(int n,int minutes){
        Routine r=make(2,"Water reminders",n,"Drink water",minutes*60,"Take a water break.");
        r.steps.get(0).sound=ALARM;return r;
    }
    static Routine pomodoro(int focus,int rest,int cycles,int longBreak){
        Routine r=new Routine("Pomodoro "+focus+" / "+rest,"Study");r.id="preset:"+r.name;
        for(int i=1;i<=cycles;i++){
            r.steps.add(new Step("Focus "+i,focus*60,"Work on one task. Write down distractions for later.",CHIME));
            boolean last=i==cycles;
            r.steps.add(new Step(last?"Long break":"Short break",(last?longBreak:rest)*60,
                last?"Review what you completed.":"Step away from the screen.",CHIME));
        }
        return r;
    }
    static List<Routine> presets(){
        return Arrays.asList(
          pomodoro(25,5,4,20),pomodoro(30,5,4,20),pomodoro(50,10,2,20),
          make(0,"Active recall",1,"Study",1200,"Choose one concept.","Recall",300,"Close the book and list what you remember.","Check",300,"Correct gaps using your notes."),
          make(0,"Feynman technique",1,"Learn",900,"Choose a concept.","Explain",300,"Teach it in simple words.","Find gaps",300,"What was hard to explain?","Simplify",300,"Try again with an example."),
          make(0,"Exam rehearsal",1,"Practice exam",3600,"Set your own exam rules.","Review",900,"Mark errors and plan a review."),
          make(0,"Interleaving",2,"Topic A",1200,"Solve a problem.","Topic B",1200,"Switch problem types.","Compare",300,"How did the methods differ?"),
          make(1,"Deep work",1,"Focus",5400,"Choose a deliverable.","Recover",900,"Leave your desk."),
          make(1,"52 / 17",2,"Work",3120,"Work through one priority.","Break",1020,"Rest before returning."),
          make(1,"Coding sprint",1,"Build",2700,"Implement one feature.","Test",600,"Check edge cases.","Review",300,"Write a commit summary."),
          water(20,15),make(2,"Screen breaks",4,"Screen time",1200,"Prepare to pause.","Look away",20,"Look at a distant object."),
          make(2,"Desk breaks",4,"Desk time",1800,"Wrap up this task.","Move",120,"Take a short walk if comfortable."),
          make(3,"Work / rest",8,"Activity",40,"Choose a comfortable pace.","Rest",20,"Recover."),
          make(3,"Interval rounds",6,"Round",180,"Move at your own pace.","Recovery",60,"Rest between rounds."),
          make(4,"Quiet moment",1,"Settle",60,"Sit comfortably.","Meditate",300,"Notice your breathing.","Reflect",60,"Notice how you feel."),
          make(4,"Journal",1,"Reflect",300,"What mattered today?","Plan",180,"Pick one goal for tomorrow."),
          make(5,"Leave on time",1,"Get ready",900,"Get dressed.","Breakfast",900,"Take a breakfast break.","Pack",300,"Keys, wallet, laptop, charger.","Leave",60,"Head out."),
          make(5,"Evening reset",1,"Tidy up",600,"Put away distractions.","Prepare",300,"Pack for tomorrow.","Wind down",1200,"Read or relax."),
          make(6,"Tea timer",1,"Steep",180,"Remove the tea bag."),
          make(6,"Meal prep",1,"Prep",900,"Gather and chop ingredients.","Cook",1200,"Check the recipe.","Clean up",600,"Wash up and store leftovers."),
          make(7,"Chess practice",1,"Puzzles",900,"Calculate before moving.","Play",1800,"Practice one opening.","Analyze",900,"Find the turning point."),
          make(7,"Language practice",1,"Vocabulary",600,"Review words.","Listen",600,"Listen to a short passage.","Speak",600,"Retell it aloud.")
        );
    }
}
