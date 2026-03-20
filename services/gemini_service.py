import os
import json
from google import genai
from dotenv import load_dotenv
from models import EvaluateRequest, AnswerEvaluation

load_dotenv()

client = genai.Client(api_key=os.getenv("GEMINI_API_KEY"))


def evaluate_mcq(req: EvaluateRequest) -> AnswerEvaluation:
    correct = req.correct_answer.strip().upper() == req.student_answer.strip().upper()
    return AnswerEvaluation(
        marks_awarded=req.max_marks if correct else 0,
        max_marks=req.max_marks,
        is_correct=correct,
        feedback="Correct answer!" if correct else f"Incorrect. The correct answer was: {req.correct_answer}",
        percentage=100.0 if correct else 0.0
    )


def evaluate_with_ai(req: EvaluateRequest) -> AnswerEvaluation:
    prompt = f"""
You are a strict but fair exam evaluator.

Question: {req.question_text}
Model Answer: {req.correct_answer}
Student Answer: {req.student_answer}
Maximum Marks: {req.max_marks}

Evaluate the student's answer and respond ONLY in this exact JSON format with no extra text:
{{
  "marks_awarded": <integer between 0 and {req.max_marks}>,
  "is_correct": <true or false>,
  "feedback": "<1-2 sentence feedback for the student>"
}}
"""
    try:
        response = client.models.generate_content(
            model="gemini-1.5-flash",
            contents=prompt
        )
        text = response.text.strip()

        # Clean markdown if present
        if "```json" in text:
            text = text.split("```json")[1].split("```")[0].strip()
        elif "```" in text:
            text = text.split("```")[1].split("```")[0].strip()

        data = json.loads(text)
        marks = max(0, min(int(data["marks_awarded"]), req.max_marks))
        percentage = round((marks / req.max_marks) * 100, 1) if req.max_marks > 0 else 0.0

        return AnswerEvaluation(
            marks_awarded=marks,
            max_marks=req.max_marks,
            is_correct=bool(data["is_correct"]),
            feedback=str(data["feedback"]),
            percentage=percentage
        )

    except Exception as e:
        print(f"Gemini AI error: {e}")
        return heuristic_evaluate(req)


def heuristic_evaluate(req: EvaluateRequest) -> AnswerEvaluation:
    model_words = [w for w in req.correct_answer.lower().split() if len(w) > 3]
    student_lower = req.student_answer.lower()
    matched = sum(1 for w in model_words if w in student_lower)
    total = len(model_words) if model_words else 1
    ratio = matched / total
    marks = round(ratio * req.max_marks)
    percentage = round(ratio * 100, 1)

    return AnswerEvaluation(
        marks_awarded=marks,
        max_marks=req.max_marks,
        is_correct=ratio >= 0.7,
        feedback=f"{percentage}% keyword match. {'Good answer!' if ratio >= 0.7 else 'Review the model answer.'}",
        percentage=percentage
    )


def generate_overall_feedback(student_name: str, exam_title: str,
                               score: int, max_score: int, passed: bool) -> str:
    percentage = round((score / max_score) * 100, 1) if max_score > 0 else 0
    prompt = f"""
Write a brief 2-3 sentence encouraging performance summary for a student.
Student: {student_name}
Exam: {exam_title}
Score: {score}/{max_score} ({percentage}%)
Result: {"PASSED" if passed else "FAILED"}
Keep it professional and motivating.
"""
    try:
        response = client.models.generate_content(
            model="gemini-1.5-flash",
            contents=prompt
        )
        return response.text.strip()
    except Exception as e:
        print(f"Overall feedback error: {e}")
        result = "PASSED ✓" if passed else "FAILED ✗"
        return f"{student_name} scored {score}/{max_score} ({percentage}%) — {result}"