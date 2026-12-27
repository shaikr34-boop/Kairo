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
        List<Routine> all=Arrays.asList(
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
          make(7,"Language practice",1,"Vocabulary",600,"Review words.","Listen",600,"Listen to a short passage.","Speak",600,"Retell it aloud."),
          make(0, "Flashcard ladder", 2, "Review", 300, "Flip through familiar cards", "Retry", 180, "Repeat only missed cards", "Recall", 120, "Answer without hints"),
          make(0, "Cornell notes", 1, "Record", 1200, "Capture key points", "Cues", 420, "Write questions in the margin", "Summary", 180, "Sum up the page"),
          make(0, "Blurting", 2, "Brain dump", 300, "Write everything from memory", "Correct", 240, "Fill gaps in a second color", "Retry", 120, "Reconstruct the hardest idea"),
          make(0, "Problem set", 3, "Solve", 720, "Try one problem independently", "Verify", 240, "Check each step", "Log", 120, "Note the source of errors"),
          make(0, "Research paper reading", 1, "Survey", 300, "Read the abstract and headings", "Inspect", 900, "Trace a result to a figure", "Critique", 600, "Write one limitation"),
          make(0, "Essay drafting", 1, "Outline", 480, "Order the main claims", "Draft", 1800, "Write without revising", "Edit", 720, "Check evidence for each claim"),
          make(0, "Vocabulary quiz", 3, "Prompt", 180, "Cover the translations", "Use", 240, "Make original sentences", "Check", 120, "Revisit unfamiliar words"),
          make(0, "Lecture review", 1, "Rebuild", 600, "Recreate the outline from memory", "Compare", 300, "Consult your notes", "Ask", 180, "List questions for class"),
          make(0, "Group study", 3, "Teach", 360, "Explain one topic", "Questions", 240, "Invite challenges", "Rotate", 60, "Choose the next speaker"),
          make(1, "Inbox triage", 1, "Sort", 300, "Flag urgent items", "Reply", 720, "Answer short requests", "Schedule", 180, "Reserve time for longer replies"),
          make(1, "Daily standup", 1, "Updates", 360, "Share progress", "Blockers", 300, "Identify dependencies", "Next steps", 240, "Assign follow-ups"),
          make(1, "Time blocking", 1, "Collect", 240, "List open tasks", "Prioritize", 240, "Rank three outcomes", "Schedule", 420, "Reserve calendar blocks"),
          make(1, "Brainstorm", 1, "Generate", 480, "Write freely", "Cluster", 300, "Group related ideas", "Vote", 120, "Select one idea"),
          make(1, "Code review", 1, "Context", 300, "Read the change description", "Inspect", 900, "Follow the main path", "Feedback", 300, "Suggest a concrete test"),
          make(1, "Meeting wrap-up", 1, "Decisions", 180, "List what changed", "Owners", 120, "Assign actions and dates"),
          make(1, "Writing sprint", 2, "Write", 1200, "Finish one section", "Edit", 300, "Cut repetition", "Break", 180, "Step away"),
          make(1, "Design critique", 1, "Present", 300, "Explain the user problem", "Discuss", 600, "Identify friction", "Prioritize", 300, "Choose revisions"),
          make(1, "Weekly planning", 1, "Review", 600, "Compare plans with outcomes", "Plan", 900, "Choose next milestones", "Buffer", 300, "Leave space for surprises"),
          make(1, "Admin batch", 2, "Paperwork", 900, "Complete similar forms together", "File", 300, "Store copies"),
          make(1, "Project kickoff", 1, "Scope", 600, "Agree on deliverables", "Risks", 480, "Identify unknowns", "Owners", 420, "Assign first actions"),
          make(1, "Presentation rehearsal", 2, "Present", 600, "Speak through the slides", "Reflect", 180, "Note where you rushed", "Revise", 120, "Trim one slide"),
          make(1, "End of workday", 1, "Close", 300, "Save open documents", "Tomorrow", 300, "Write the first task", "Shutdown", 120, "Clear the workspace"),
          make(2, "Morning daylight", 1, "Outside", 600, "Spend time outdoors if convenient", "Check-in", 120, "Notice your energy"),
          make(2, "Lunch away from screens", 1, "Unplug", 120, "Put work aside", "Lunch", 1500, "Take an uninterrupted meal break", "Return", 180, "Reset the desk"),
          make(2, "Posture check", 6, "Work", 1800, "Continue your task", "Adjust", 60, "Find a comfortable position"),
          make(2, "Fresh air break", 1, "Pause", 60, "Close the laptop", "Outside", 300, "Take a quiet break"),
          make(2, "Hand rest", 4, "Typing", 1200, "Finish a paragraph", "Rest", 60, "Let your hands relax"),
          make(2, "Evening wind-down", 1, "Disconnect", 300, "Put devices away", "Read", 900, "Pick a familiar book", "Settle", 300, "Dim the lights"),
          make(2, "Quiet rest", 1, "Settle", 120, "Find a comfortable spot", "Rest", 900, "Close your eyes if comfortable", "Return", 180, "Take your time"),
          make(2, "Desk reset", 1, "Clear", 180, "Remove clutter", "Adjust", 120, "Check chair and screen height"),
          make(2, "Listening break", 3, "Headphones", 1500, "Finish this listening block", "Quiet", 300, "Take headphones off"),
          make(2, "Outdoor lunch walk", 1, "Outward", 480, "Choose a familiar route", "Return", 480, "Head back"),
          make(2, "Screen-free hour", 1, "Offline", 2700, "Choose an activity away from screens", "Reflect", 900, "Write or draw on paper"),
          make(2, "Energy check", 3, "Activity", 2700, "Continue your routine", "Check", 120, "Decide whether to rest"),
          make(2, "Self-care break", 1, "Choose", 120, "Pick something restorative", "Enjoy", 720, "Give it your attention", "Close", 60, "Notice how you feel"),
          make(3, "HIIT", 8, "Exercise", 40, "Choose your movement and pace", "Rest", 20, "Recover before the next interval"),
          make(3, "Tabata-style timer", 8, "Activity", 20, "Use your own pace", "Rest", 10, "Pause or extend the break"),
          make(3, "Gym rest timer", 1, "Between sets", 90, "Customize to 60–180 seconds or your preferred rest"),
          make(3, "Circuit training", 3, "March", 45, "Move at a comfortable pace", "Transition", 15, "Get ready", "Chair stands", 30, "Use a stable chair", "Transition", 15, "Change position", "Wall push-ups", 20, "Choose your range", "Rest", 60, "Recover"),
          make(3, "Plank timer", 1, "Start", 15, "Choose a comfortable variation", "Hold", 15, "Breathe normally", "Continue", 15, "Rest whenever needed", "Finish", 15, "Stop if uncomfortable"),
          make(3, "Walking intervals", 6, "Walk", 180, "Choose a comfortable route", "Rest", 60, "Pause before resuming"),
          make(3, "Running intervals", 6, "Run", 60, "Choose your own pace", "Walk", 120, "Recover at a walk"),
          make(3, "Yoga", 2, "Mountain pose", 45, "Stand comfortably", "Transition", 15, "Move at your own pace", "Seated pose", 60, "Find a comfortable seat", "Rest", 30, "Pause"),
          make(3, "Boxing rounds", 6, "Round", 180, "Practice your chosen combinations", "Corner rest", 60, "Recover"),
          make(3, "Custom workout", 3, "Exercise A", 45, "Rename this stage and set your duration", "Rest", 30, "Adjust recovery", "Exercise B", 30, "Replace with another exercise", "Rest", 60, "Set round count in Repeat"),
          make(3, "Cycling intervals", 5, "Steady ride", 240, "Maintain a comfortable pace", "Easy ride", 120, "Reduce effort"),
          make(3, "Jump rope", 6, "Skip", 30, "Use an open space", "Recover", 45, "Pause"),
          make(3, "Dance practice", 4, "Sequence", 120, "Practice a short combination", "Break", 60, "Review the next moves"),
          make(3, "Mobility flow", 2, "Upper body", 60, "Choose familiar movements", "Lower body", 60, "Stay in a comfortable range", "Rest", 30, "Pause"),
          make(4, "Breath awareness", 1, "Settle", 60, "Sit comfortably", "Observe", 240, "Notice your natural breath", "Return", 60, "Look around"),
          make(4, "Body scan", 1, "Feet", 120, "Notice contact with the floor", "Torso", 180, "Notice movement", "Face", 120, "Let your jaw relax"),
          make(4, "Gratitude journal", 1, "List", 180, "Write three specific moments", "Reflect", 120, "Why did one matter?"),
          make(4, "Mindful walking", 2, "Steps", 180, "Notice the rhythm of walking", "Surroundings", 120, "Observe your surroundings"),
          make(4, "Five senses", 1, "Sight", 60, "Notice colors", "Touch", 60, "Notice textures", "Hearing", 60, "Listen for nearby sounds", "Smell", 60, "Notice scents", "Taste", 60, "Notice any taste"),
          make(4, "Loving kindness", 1, "Self", 180, "Offer yourself a kind thought", "Others", 180, "Extend it to someone else", "Close", 60, "Pause quietly"),
          make(4, "Thought labeling", 2, "Observe", 180, "Notice thoughts as they come", "Label", 60, "Name a recurring theme"),
          make(4, "Silent sitting", 1, "Arrive", 60, "Get comfortable", "Silence", 600, "Sit quietly", "Return", 60, "Notice the room"),
          make(4, "Intention setting", 1, "Reflect", 120, "Consider what matters today", "Choose", 120, "Write a single intention", "Act", 60, "Identify a first step"),
          make(4, "Mindful listening", 1, "Near", 120, "Notice nearby sounds", "Far", 120, "Listen for distant sounds", "Whole", 60, "Listen to both"),
          make(4, "Creative pause", 1, "Doodle", 240, "Draw without a goal", "Observe", 60, "Look at what emerged"),
          make(4, "Before a meeting", 1, "Pause", 30, "Set aside the previous task", "Focus", 30, "Choose one question"),
          make(4, "Nature observation", 1, "Look", 180, "Notice a natural detail", "Listen", 180, "Attend to changes", "Sketch", 240, "Draw what you noticed"),
          make(4, "Evening reflection", 1, "Recall", 240, "Remember one meaningful moment", "Release", 180, "Write down unfinished thoughts", "Close", 60, "Put the journal away"),
          make(5, "Room reset", 1, "Collect", 300, "Put stray items in a basket", "Return", 420, "Put items away", "Finish", 180, "Clear surfaces"),
          make(5, "Laundry day", 1, "Sort", 300, "Check care labels", "Wash", 2400, "Match the machine cycle", "Dry", 2700, "Adjust to the actual cycle", "Fold", 600, "Put clothes away"),
          make(5, "Morning routine", 1, "Prepare", 600, "Get dressed", "Breakfast", 900, "Take time to eat", "Plan", 300, "Check your schedule"),
          make(5, "Grocery trip", 1, "List", 300, "Check pantry staples", "Shop", 1500, "Work through your list", "Unpack", 600, "Put purchases away"),
          make(5, "Packing checklist", 1, "Clothes", 600, "Pack by day", "Essentials", 300, "Check documents and chargers", "Review", 180, "Check your list"),
          make(5, "Budget review", 1, "Collect", 300, "Gather receipts", "Sort", 600, "Group spending", "Review", 300, "Note upcoming expenses"),
          make(5, "Declutter a drawer", 1, "Empty", 180, "Lay items out", "Sort", 480, "Keep or donate", "Replace", 240, "Return essentials"),
          make(5, "Houseplant care", 1, "Inspect", 300, "Check soil and leaves", "Care", 300, "Follow each plant’s needs"),
          make(5, "Reading break", 1, "Read", 1200, "Finish a few pages", "Bookmark", 120, "Write down a favorite line"),
          make(5, "Family game night", 3, "Play", 720, "Complete a round", "Switch", 120, "Rotate players"),
          make(5, "Pet playtime", 2, "Play", 300, "Choose a favorite toy", "Pause", 120, "Follow your pet’s cues"),
          make(5, "Weekly reset", 1, "Calendar", 600, "Review upcoming commitments", "Supplies", 300, "List essentials", "Prepare", 600, "Set out Monday items"),
          make(5, "Photo cleanup", 2, "Select", 480, "Mark favorite shots", "Organize", 240, "Group photos by event"),
          make(5, "Errand planning", 1, "List", 180, "Write down stops", "Route", 240, "Group nearby errands", "Pack", 180, "Gather what you need"),
          make(6, "French press", 1, "Steep", 240, "Adjust for your coffee", "Pour", 60, "Serve when ready"),
          make(6, "Pour-over coffee", 1, "Bloom", 30, "Follow your brewing method", "Pour", 120, "Add water gradually", "Drain", 45, "Check the flow"),
          make(6, "Green tea", 1, "Steep", 120, "Adjust to the tea label", "Serve", 30, "Remove leaves"),
          make(6, "Herbal tea", 1, "Infuse", 300, "Follow the package instructions", "Strain", 30, "Remove herbs"),
          make(6, "Pasta check", 1, "Cook", 480, "Set to package time", "Check", 60, "Test texture before draining"),
          make(6, "Rice soaking", 1, "Soak", 1200, "Adjust for the rice variety", "Drain", 120, "Follow your recipe"),
          make(6, "Oatmeal", 1, "Simmer", 300, "Follow the package timing", "Top", 120, "Add toppings"),
          make(6, "Bread dough", 1, "Mix", 300, "Combine ingredients", "Knead", 480, "Follow your recipe", "Rise", 3600, "Check dough expansion"),
          make(6, "Pizza prep", 1, "Prepare", 600, "Set out toppings", "Shape", 300, "Shape the dough", "Assemble", 300, "Add sauce and toppings"),
          make(6, "Cookie batch", 2, "Portion", 240, "Space dough on tray", "Bake check", 600, "Adjust to the recipe", "Cool", 300, "Check before moving"),
          make(6, "Salad prep", 1, "Wash", 180, "Rinse produce", "Chop", 480, "Prepare ingredients", "Dress", 120, "Toss before serving"),
          make(6, "Soup check", 3, "Simmer", 600, "Monitor the pot", "Stir", 30, "Check liquid level"),
          make(6, "Mise en place", 1, "Read", 180, "Check recipe and equipment", "Measure", 420, "Portion ingredients", "Arrange", 300, "Order by use"),
          make(6, "Kitchen cleanup", 1, "Dishes", 480, "Wash cookware", "Counters", 240, "Wipe surfaces", "Reset", 180, "Return tools"),
          make(7, "Guitar practice", 1, "Warm-up", 300, "Play slowly", "Chords", 600, "Change between two shapes", "Song", 600, "Practice a section"),
          make(7, "Piano practice", 1, "Scales", 300, "Start slowly", "Passage", 720, "Isolate a difficult bar", "Play", 480, "Connect sections"),
          make(7, "Sketching", 3, "Gesture", 60, "Capture the main shape", "Draw", 300, "Add structure", "Review", 60, "Check proportions"),
          make(7, "Mobile photography", 1, "Scout", 300, "Find a subject", "Shoot", 600, "Try three angles", "Select", 300, "Compare compositions"),
          make(7, "Photo editing", 1, "Select", 240, "Choose one frame", "Adjust", 600, "Work on light and color", "Compare", 180, "Check the original"),
          make(7, "Typing practice", 3, "Accuracy", 180, "Prioritize clean keystrokes", "Speed", 60, "Type a timed passage", "Review", 60, "Repeat missed words"),
          make(7, "Public speaking", 3, "Prepare", 60, "Choose a prompt", "Speak", 120, "Make one clear point", "Reflect", 60, "Check pacing"),
          make(7, "Interview practice", 2, "Prompt", 120, "Choose a question", "Answer", 240, "Describe a specific example", "Review", 120, "Refine your answer"),
          make(7, "Algorithm practice", 1, "Plan", 300, "Clarify constraints", "Implement", 1200, "Write a solution", "Test", 480, "Try boundary cases", "Explain", 120, "Discuss complexity"),
          make(7, "SQL practice", 1, "Inspect", 300, "Identify tables and keys", "Query", 900, "Write a join", "Verify", 300, "Check row counts"),
          make(7, "Creative writing", 1, "Prompt", 180, "Choose a character", "Scene", 900, "Write a short encounter", "Revise", 420, "Tighten the dialogue"),
          make(7, "Language shadowing", 4, "Listen", 60, "Hear a short phrase", "Repeat", 60, "Match its rhythm", "Compare", 60, "Notice differences"),
          make(7, "Calligraphy", 1, "Strokes", 300, "Repeat basic shapes", "Letters", 600, "Practice a letter family", "Phrase", 300, "Combine words"),
          make(7, "Memory practice", 3, "Encode", 120, "Associate items with places", "Retrieve", 120, "Reconstruct the list", "Check", 60, "Review omissions")
        );
        for(Routine r:all)if(r.id.equals("preset:Plank timer"))for(Step s:r.steps)s.sound=CUE;
        return all;
    }
    static boolean matches(Routine r,String text,int limit){
        if(limit>0&&r.length()>limit*60)return false;
        String q=text.trim().toLowerCase(Locale.ROOT);
        if(q.isEmpty())return true;
        StringBuilder fields=new StringBuilder(r.name).append(" ").append(r.category);
        if(r.category.equals("Kitchen"))fields.append(" cooking");
        if(r.category.equals("Fitness"))fields.append(" workout");
        for(Step s:r.steps)fields.append(" ").append(s.name);
        return fields.toString().toLowerCase(Locale.ROOT).contains(q);
    }

    // Editorial choices only. Stable sorting preserves catalog order for the other entries.
    static final String[][] picks={
        {"Pomodoro 25 / 5","Active recall","Feynman technique"},
        {"Deep work","Time blocking","Inbox triage"},
        {"Water reminders","Screen breaks","Desk breaks"},
        {"Gym rest timer","HIIT","Walking intervals"},
        {"Quiet moment","Breath awareness","Gratitude journal"},
        {"Morning routine","Room reset","Evening reset"},
        {"Tea timer","Pasta check","Meal prep"},
        {"Language practice","Typing practice","Chess practice"}
    };
    static int pick(int group,Routine r){
        for(int i=0;i<picks[group].length;i++)if(r.id.equals("preset:"+picks[group][i]))return i;
        return 3;
    }
    static ArrayList<Routine> ranked(List<Routine> all,int group,String query,int limit,Engine e){
        ArrayList<Routine> rows=new ArrayList<>();
        for(Routine r:all)if(groups[group].equals(r.category)&&matches(r,query,limit))rows.add(r);
        rows.sort((a,b)->{
            int order=Integer.compare(e.uses(b),e.uses(a));
            return order!=0?order:Integer.compare(pick(group,a),pick(group,b));
        });
        return rows;
    }
}
