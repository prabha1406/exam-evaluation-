from pydantic import BaseModel
from typing import Optional
from enum import Enum

class QuestionType(str, Enum):
    MCQ = "MCQ"
    SHORT_ANSWER = "SHORT_ANSWER"
    LONG_ANSWER = "LONG_ANSWER"

class EvaluateRequest(BaseModel):
    question_text: str
    question_type: QuestionType
    correct_answer: str
    student_answer: str
    max_marks: int

class AnswerEvaluation(BaseModel):
    marks_awarded: int
    max_marks: int
    is_correct: bool
    feedback: str
    percentage: float

class BulkEvaluateRequest(BaseModel):
    student_name: str
    exam_title: str
    passing_marks: int
    answers: list[EvaluateRequest]

class BulkEvaluationResult(BaseModel):
    total_score: int
    max_score: int
    percentage: float
    passed: bool
    overall_feedback: str
    evaluations: list[AnswerEvaluation]